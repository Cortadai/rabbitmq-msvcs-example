package com.example.auditoria.listener;

import com.example.common.config.RabbitConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Listener para procesar mensajes en la Dead Letter Queue.
 * Implementa logica de reintento con contador y parking lot.
 */
@Component
public class DlqListener {

    private static final Logger log = LoggerFactory.getLogger(DlqListener.class);
    private static final String X_DEATH_HEADER = "x-death";
    private static final String RETRY_COUNT_HEADER = "x-retry-count";

    private final RabbitTemplate rabbitTemplate;

    public DlqListener(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /**
     * Procesa mensajes que llegaron a la DLQ.
     * Si no ha excedido MAX_RETRY_ATTEMPTS, lo reenvía a la cola original.
     * Si excede, lo envía al parking lot.
     */
    @RabbitListener(queues = RabbitConstants.DLQ_QUEUE)
    public void processDlqMessage(Message failedMessage) {
        Map<String, Object> headers = failedMessage.getMessageProperties().getHeaders();

        // Obtener contador de reintentos
        int retryCount = getRetryCount(headers);
        String originalQueue = getOriginalQueue(headers);
        String originalExchange = getOriginalExchange(headers);
        String originalRoutingKey = getOriginalRoutingKey(headers);

        log.warn("[DLQ] Mensaje fallido recibido. Intento: {}/{}, Cola original: {}, Exchange: {}, RoutingKey: {}",
                retryCount + 1, RabbitConstants.MAX_RETRY_ATTEMPTS,
                originalQueue, originalExchange, originalRoutingKey);

        logMessageDetails(failedMessage, headers);

        if (retryCount < RabbitConstants.MAX_RETRY_ATTEMPTS - 1) {
            // Reintentar: incrementar contador y reenviar
            retryCount++;
            failedMessage.getMessageProperties().setHeader(RETRY_COUNT_HEADER, retryCount);

            log.info("[DLQ] Reintentando mensaje (intento {}). Reenviando a exchange: {}, routingKey: {}",
                    retryCount, originalExchange, originalRoutingKey);

            // Esperar backoff antes de reenviar (backoff exponencial simple)
            sleepWithBackoff(retryCount);

            if (originalExchange != null && originalRoutingKey != null) {
                rabbitTemplate.send(originalExchange, originalRoutingKey, failedMessage);
            } else if (originalQueue != null) {
                rabbitTemplate.send("", originalQueue, failedMessage);
            }
        } else {
            // Excedio reintentos: enviar a parking lot
            log.error("[DLQ] Mensaje excedio {} reintentos. Enviando a PARKING LOT: {}",
                    RabbitConstants.MAX_RETRY_ATTEMPTS, RabbitConstants.PARKING_LOT_QUEUE);

            failedMessage.getMessageProperties().setHeader("x-parking-lot-reason",
                    "Exceeded max retries: " + RabbitConstants.MAX_RETRY_ATTEMPTS);
            failedMessage.getMessageProperties().setHeader("x-original-queue", originalQueue);
            failedMessage.getMessageProperties().setHeader("x-original-exchange", originalExchange);
            failedMessage.getMessageProperties().setHeader("x-original-routing-key", originalRoutingKey);

            rabbitTemplate.send("", RabbitConstants.PARKING_LOT_QUEUE, failedMessage);
        }
    }

    private int getRetryCount(Map<String, Object> headers) {
        Object retryCountObj = headers.get(RETRY_COUNT_HEADER);
        if (retryCountObj instanceof Integer) {
            return (Integer) retryCountObj;
        }
        return 0;
    }

    @SuppressWarnings("unchecked")
    private String getOriginalQueue(Map<String, Object> headers) {
        List<Map<String, ?>> xDeath = (List<Map<String, ?>>) headers.get(X_DEATH_HEADER);
        if (xDeath != null && !xDeath.isEmpty()) {
            return (String) xDeath.get(0).get("queue");
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private String getOriginalExchange(Map<String, Object> headers) {
        List<Map<String, ?>> xDeath = (List<Map<String, ?>>) headers.get(X_DEATH_HEADER);
        if (xDeath != null && !xDeath.isEmpty()) {
            return (String) xDeath.get(0).get("exchange");
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private String getOriginalRoutingKey(Map<String, Object> headers) {
        List<Map<String, ?>> xDeath = (List<Map<String, ?>>) headers.get(X_DEATH_HEADER);
        if (xDeath != null && !xDeath.isEmpty()) {
            List<String> routingKeys = (List<String>) xDeath.get(0).get("routing-keys");
            if (routingKeys != null && !routingKeys.isEmpty()) {
                return routingKeys.get(0);
            }
        }
        return null;
    }

    private void logMessageDetails(Message message, Map<String, Object> headers) {
        try {
            String payload = new String(message.getBody());
            if (payload.length() > 500) {
                payload = payload.substring(0, 500) + "...";
            }
            log.debug("[DLQ] Payload: {}", payload);
            log.debug("[DLQ] Headers: {}", headers);
        } catch (Exception e) {
            log.debug("[DLQ] No se pudo leer el payload del mensaje");
        }
    }

    private void sleepWithBackoff(int retryCount) {
        long delay = (long) (RabbitConstants.INITIAL_RETRY_DELAY *
                            Math.pow(RabbitConstants.RETRY_MULTIPLIER, retryCount - 1));
        delay = Math.min(delay, RabbitConstants.MAX_RETRY_DELAY);

        try {
            log.debug("[DLQ] Esperando {}ms antes de reintentar", delay);
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
