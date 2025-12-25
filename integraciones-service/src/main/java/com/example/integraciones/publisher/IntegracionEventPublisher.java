package com.example.integraciones.publisher;

import com.example.common.config.RabbitConstants;
import com.example.common.dto.SolicitudDTO;
import com.example.common.events.EventType;
import com.example.common.events.SolicitudEvent;
import com.example.integraciones.service.IntegracionOrchestrator.IntegracionesResumen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Publica eventos cuando las integraciones se completan.
 */
@Component
public class IntegracionEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(IntegracionEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public IntegracionEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishIntegracionCompletada(SolicitudDTO solicitud, IntegracionesResumen resumen) {
        SolicitudEvent event = SolicitudEvent.of(EventType.INTEGRACION_COMPLETADA, solicitud);

        log.info("[PUBLISHER] Publicando {} | solicitudId: {} | exitoso: {}",
                event.type(), solicitud.id(), resumen.exitoso());

        rabbitTemplate.convertAndSend(
                RabbitConstants.SOLICITUDES_EXCHANGE,
                event.getRoutingKey(),
                event
        );

        log.debug("[PUBLISHER] Evento publicado correctamente");
    }
}
