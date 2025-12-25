package com.example.notificaciones.listener;

import com.example.common.config.RabbitConstants;
import com.example.common.dto.SolicitudDTO;
import com.example.common.events.SolicitudEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Listener que procesa eventos para enviar notificaciones.
 * Simula envio de email y SMS.
 */
@Component
public class NotificacionesListener {

    private static final Logger log = LoggerFactory.getLogger(NotificacionesListener.class);

    @RabbitListener(queues = RabbitConstants.NOTIFICACIONES_QUEUE)
    public void handleEvent(SolicitudEvent event) {
        SolicitudDTO sol = event.solicitud();

        log.info("[NOTIF] Evento recibido: {} | solicitudId: {}", event.type(), sol.id());

        switch (event.type()) {
            case SOLICITUD_CREADA -> {
                simulateEmail(sol.email(),
                        "Solicitud recibida",
                        "confirmacion-solicitud",
                        Map.of("id", sol.id(), "tipo", sol.tipo()));
            }
            case SOLICITUD_VALIDADA -> {
                simulateEmail(sol.email(),
                        "Solicitud en proceso",
                        "solicitud-en-proceso",
                        Map.of("id", sol.id()));
            }
            case SOLICITUD_RECHAZADA -> {
                simulateEmail(sol.email(),
                        "Solicitud rechazada",
                        "solicitud-rechazada",
                        Map.of("id", sol.id(), "motivo", event.motivo() != null ? event.motivo() : "N/A"));
                simulateSms(sol.telefono(),
                        "Su solicitud " + sol.id().substring(0, 8) + " ha sido rechazada");
            }
            case SOLICITUD_APROBADA -> {
                simulateEmail(sol.email(),
                        "Solicitud aprobada!",
                        "solicitud-aprobada",
                        Map.of("id", sol.id()));
                simulateSms(sol.telefono(),
                        "Enhorabuena! Su solicitud " + sol.id().substring(0, 8) + " ha sido aprobada");
            }
            case DOCUMENTO_GENERADO -> {
                simulateEmail(sol.email(),
                        "Documento disponible",
                        "documento-disponible",
                        Map.of("id", sol.id(), "url", event.documentoUrl() != null ? event.documentoUrl() : "N/A"));
            }
            case INTEGRACION_COMPLETADA -> {
                simulateEmail(sol.email(),
                        "Integraciones completadas",
                        "integraciones-completadas",
                        Map.of("id", sol.id(), "tipo", sol.tipo()));
            }
        }
    }

    private void simulateEmail(String to, String subject, String template, Map<String, String> vars) {
        log.info("====================================");
        log.info("[EMAIL] ENVIADO");
        log.info("  To: {}", to);
        log.info("  Subject: {}", subject);
        log.info("  Template: {}", template);
        log.info("  Variables: {}", vars);
        log.info("====================================");
    }

    private void simulateSms(String phone, String message) {
        log.info("------------------------------------");
        log.info("[SMS] ENVIADO");
        log.info("  To: {}", phone);
        log.info("  Message: {}", message);
        log.info("------------------------------------");
    }
}
