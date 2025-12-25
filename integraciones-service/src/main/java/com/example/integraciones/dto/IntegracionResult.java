package com.example.integraciones.dto;

import java.time.Instant;

/**
 * Resultado de una integracion con sistema externo.
 */
public record IntegracionResult(
        String sistema,
        boolean exitoso,
        String codigo,
        String mensaje,
        long tiempoMs,
        Instant timestamp
) {
    public static IntegracionResult exito(String sistema, String codigo, String mensaje, long tiempoMs) {
        return new IntegracionResult(sistema, true, codigo, mensaje, tiempoMs, Instant.now());
    }

    public static IntegracionResult error(String sistema, String mensaje, long tiempoMs) {
        return new IntegracionResult(sistema, false, "ERROR", mensaje, tiempoMs, Instant.now());
    }
}
