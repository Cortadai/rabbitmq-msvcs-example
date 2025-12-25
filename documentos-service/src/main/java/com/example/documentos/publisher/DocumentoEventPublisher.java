package com.example.documentos.publisher;

import com.example.common.config.RabbitConstants;
import com.example.common.dto.SolicitudDTO;
import com.example.common.events.EventType;
import com.example.common.events.SolicitudEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Publica eventos cuando se genera un documento.
 */
@Component
public class DocumentoEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(DocumentoEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public DocumentoEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishDocumentoGenerado(SolicitudDTO solicitud, String documentoUrl) {
        SolicitudEvent event = SolicitudEvent.documentoGenerado(solicitud, documentoUrl);

        log.info("[PUBLISHER] Publicando {} | solicitudId: {} | url: {}",
                event.type(), solicitud.id(), documentoUrl);

        rabbitTemplate.convertAndSend(
                RabbitConstants.SOLICITUDES_EXCHANGE,
                event.getRoutingKey(),
                event
        );

        log.debug("[PUBLISHER] Evento publicado correctamente");
    }
}
