package com.example.common.dto;

/**
 * Request para crear una nueva solicitud.
 *
 * @param solicitante Nombre del solicitante
 * @param email       Email de contacto
 * @param telefono    Telefono de contacto
 * @param tipo        Tipo de solicitud (LICENCIA, PERMISO, AUTORIZACION)
 * @param descripcion Descripcion detallada
 */
public record CrearSolicitudRequest(
        String solicitante,
        String email,
        String telefono,
        String tipo,
        String descripcion
) {
}
