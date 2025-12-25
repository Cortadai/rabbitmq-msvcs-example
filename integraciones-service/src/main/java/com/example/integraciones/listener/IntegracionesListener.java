package com.example.integraciones.listener;

import com.example.common.config.RabbitConstants;
import com.example.common.dto.SolicitudDTO;
import com.example.common.events.EventType;
import com.example.common.events.SolicitudEvent;
import com.example.integraciones.publisher.IntegracionEventPublisher;
import com.example.integraciones.service.IntegracionOrchestrator;
import com.example.integraciones.service.IntegracionOrchestrator.IntegracionesResumen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Listener que consume eventos SOLICITUD_APROBADA
 * e inicia el proceso de integraciones con sistemas externos.
 */
@Component
public class IntegracionesListener {

    private static final Logger log = LoggerFactory.getLogger(IntegracionesListener.class);

    private final IntegracionOrchestrator orchestrator;
    private final IntegracionEventPublisher eventPublisher;

    public IntegracionesListener(IntegracionOrchestrator orchestrator,
                                  IntegracionEventPublisher eventPublisher) {
        this.orchestrator = orchestrator;
        this.eventPublisher = eventPublisher;
    }

    @RabbitListener(queues = RabbitConstants.INTEGRACIONES_QUEUE)
    public void handleSolicitudAprobada(SolicitudEvent event) {
        if (event.type() != EventType.SOLICITUD_APROBADA) {
            log.warn("[INTEGRACIONES] Evento ignorado (tipo inesperado): {}", event.type());
            return;
        }

        SolicitudDTO solicitud = event.solicitud();
        log.info("[INTEGRACIONES] Procesando solicitud aprobada: {}", solicitud.id());

        // Ejecutar integraciones
        IntegracionesResumen resumen = orchestrator.ejecutarIntegraciones(solicitud);

        // Publicar evento de integracion completada
        eventPublisher.publishIntegracionCompletada(solicitud, resumen);

        log.info("[INTEGRACIONES] Proceso completado para solicitud: {} | Resultado: {}",
                solicitud.id(), resumen.exitoso() ? "EXITOSO" : "CON_ERRORES");
    }
}
