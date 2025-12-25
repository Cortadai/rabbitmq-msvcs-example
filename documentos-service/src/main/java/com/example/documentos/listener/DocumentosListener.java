package com.example.documentos.listener;

import com.example.common.config.RabbitConstants;
import com.example.common.dto.SolicitudDTO;
import com.example.common.events.EventType;
import com.example.common.events.SolicitudEvent;
import com.example.documentos.publisher.DocumentoEventPublisher;
import com.example.documentos.service.DocumentoGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Listener que consume eventos SOLICITUD_APROBADA
 * y genera documentos PDF.
 */
@Component
public class DocumentosListener {

    private static final Logger log = LoggerFactory.getLogger(DocumentosListener.class);

    private final DocumentoGenerator documentoGenerator;
    private final DocumentoEventPublisher eventPublisher;

    public DocumentosListener(DocumentoGenerator documentoGenerator,
                              DocumentoEventPublisher eventPublisher) {
        this.documentoGenerator = documentoGenerator;
        this.eventPublisher = eventPublisher;
    }

    @RabbitListener(queues = RabbitConstants.DOCUMENTOS_QUEUE)
    public void handleSolicitudAprobada(SolicitudEvent event) {
        if (event.type() != EventType.SOLICITUD_APROBADA) {
            log.warn("[DOCS] Evento ignorado (tipo inesperado): {}", event.type());
            return;
        }

        SolicitudDTO solicitud = event.solicitud();
        log.info("[DOCS] Procesando solicitud aprobada: {}", solicitud.id());

        // Generar documento
        String documentoUrl = documentoGenerator.generarDocumento(solicitud);

        // Publicar evento de documento generado
        eventPublisher.publishDocumentoGenerado(solicitud, documentoUrl);

        log.info("[DOCS] Documento generado y evento publicado para solicitud: {}", solicitud.id());
    }
}
