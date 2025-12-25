package com.example.solicitudes.publisher;

import com.example.common.config.RabbitConstants;
import com.example.common.events.SolicitudEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Publisher de eventos a RabbitMQ.
 */
@Component
public class EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(EventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public EventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /**
     * Publica un evento al Topic Exchange con su routing key correspondiente.
     *
     * @param event El evento a publicar
     */
    public void publish(SolicitudEvent event) {
        String routingKey = event.getRoutingKey();

        log.info("[PUBLISHER] Publicando evento: {} | routingKey: {} | solicitudId: {}",
                event.type(), routingKey, event.solicitud().id());

        rabbitTemplate.convertAndSend(
                RabbitConstants.SOLICITUDES_EXCHANGE,
                routingKey,
                event
        );

        log.debug("[PUBLISHER] Evento publicado exitosamente");
    }
}
