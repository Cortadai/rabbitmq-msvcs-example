package com.example.common.events;

import com.example.common.dto.SolicitudDTO;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.Instant;
import java.util.UUID;

/**
 * Evento de dominio para cambios en solicitudes.
 *
 * @param eventId      Identificador unico del evento
 * @param type         Tipo de evento
 * @param solicitud    Datos de la solicitud
 * @param motivo       Motivo (usado en rechazos)
 * @param documentoUrl URL del documento (usado en DOCUMENTO_GENERADO)
 * @param timestamp    Momento del evento
 */
public record SolicitudEvent(
        String eventId,
        EventType type,
        SolicitudDTO solicitud,
        String motivo,
        String documentoUrl,
        Instant timestamp
) {
    /**
     * Factory para eventos genericos.
     */
    public static SolicitudEvent of(EventType type, SolicitudDTO solicitud) {
        return new SolicitudEvent(
                UUID.randomUUID().toString(),
                type,
                solicitud,
                null,
                null,
                Instant.now()
        );
    }

    /**
     * Factory para evento de rechazo con motivo.
     */
    public static SolicitudEvent rechazo(SolicitudDTO solicitud, String motivo) {
        return new SolicitudEvent(
                UUID.randomUUID().toString(),
                EventType.SOLICITUD_RECHAZADA,
                solicitud,
                motivo,
                null,
                Instant.now()
        );
    }

    /**
     * Factory para evento de documento generado.
     */
    public static SolicitudEvent documentoGenerado(SolicitudDTO solicitud, String url) {
        return new SolicitudEvent(
                UUID.randomUUID().toString(),
                EventType.DOCUMENTO_GENERADO,
                solicitud,
                null,
                url,
                Instant.now()
        );
    }

    /**
     * Obtiene la routing key para RabbitMQ basada en el tipo de evento.
     */
    @JsonIgnore
    public String getRoutingKey() {
        return switch (type) {
            case SOLICITUD_CREADA -> "solicitud.creada";
            case SOLICITUD_VALIDADA -> "solicitud.validada";
            case SOLICITUD_RECHAZADA -> "solicitud.rechazada";
            case SOLICITUD_APROBADA -> "solicitud.aprobada";
            case DOCUMENTO_GENERADO -> "documento.generado";
            case INTEGRACION_COMPLETADA -> "integracion.completada";
        };
    }
}
