package com.example.common.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO para representar una solicitud en el sistema.
 *
 * @param id          Identificador unico
 * @param solicitante Nombre del solicitante
 * @param email       Email de contacto
 * @param telefono    Telefono de contacto (formato +34XXXXXXXXX)
 * @param tipo        Tipo de solicitud (LICENCIA, PERMISO, AUTORIZACION)
 * @param descripcion Descripcion detallada
 * @param estado      Estado actual (PENDIENTE, VALIDADA, RECHAZADA, APROBADA)
 * @param createdAt   Fecha de creacion
 */
public record SolicitudDTO(
        String id,
        String solicitante,
        String email,
        String telefono,
        String tipo,
        String descripcion,
        String estado,
        Instant createdAt
) {
    /**
     * Factory para crear una nueva solicitud con estado PENDIENTE.
     */
    public static SolicitudDTO crear(String solicitante, String email,
                                      String telefono, String tipo,
                                      String descripcion) {
        return new SolicitudDTO(
                UUID.randomUUID().toString(),
                solicitante,
                email,
                telefono,
                tipo,
                descripcion,
                "PENDIENTE",
                Instant.now()
        );
    }

    /**
     * Crea una copia con nuevo estado.
     */
    public SolicitudDTO withEstado(String nuevoEstado) {
        return new SolicitudDTO(
                this.id,
                this.solicitante,
                this.email,
                this.telefono,
                this.tipo,
                this.descripcion,
                nuevoEstado,
                this.createdAt
        );
    }
}
