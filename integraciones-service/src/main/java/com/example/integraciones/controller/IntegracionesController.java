package com.example.integraciones.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Controller para health check y estado del servicio.
 */
@RestController
@RequestMapping("/api/integraciones")
public class IntegracionesController {

    @GetMapping("/status")
    public Map<String, Object> getStatus() {
        return Map.of(
                "service", "integraciones-service",
                "status", "UP",
                "sistemas", Map.of(
                        "registro_civil", "DISPONIBLE",
                        "hacienda", "DISPONIBLE",
                        "catastro", "DISPONIBLE"
                )
        );
    }
}
