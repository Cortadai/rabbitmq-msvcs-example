package com.example.auditoria.listener;

import com.example.auditoria.entity.AuditEntry;
import com.example.auditoria.repository.AuditRepository;
import com.example.common.config.RabbitConstants;
import com.example.common.events.SolicitudEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Listener que consume TODOS los eventos y los persiste en H2.
 */
@Component
public class AuditListener {

    private static final Logger log = LoggerFactory.getLogger(AuditListener.class);

    private final AuditRepository repository;

    public AuditListener(AuditRepository repository) {
        this.repository = repository;
    }

    @RabbitListener(queues = RabbitConstants.AUDITORIA_QUEUE)
    public void handleEvent(SolicitudEvent event) {
        log.info("[AUDIT] Evento recibido: {} | solicitudId: {}",
                event.type(), event.solicitud().id());

        AuditEntry entry = new AuditEntry();
        entry.setEventId(event.eventId());
        entry.setEventType(event.type().name());
        entry.setSolicitudId(event.solicitud().id());
        entry.setSolicitante(event.solicitud().solicitante());
        entry.setEstado(event.solicitud().estado());
        entry.setDetalles(buildDetalles(event));
        entry.setTimestamp(event.timestamp());

        repository.save(entry);

        log.info("[AUDIT] Evento persistido: id={} | type={} | solicitud={}",
                entry.getId(), entry.getEventType(), entry.getSolicitudId());
    }

    private String buildDetalles(SolicitudEvent event) {
        StringBuilder sb = new StringBuilder();
        sb.append("Tipo: ").append(event.solicitud().tipo());
        sb.append(" | Email: ").append(event.solicitud().email());

        if (event.motivo() != null) {
            sb.append(" | Motivo: ").append(event.motivo());
        }
        if (event.documentoUrl() != null) {
            sb.append(" | Documento: ").append(event.documentoUrl());
        }

        return sb.toString();
    }
}
