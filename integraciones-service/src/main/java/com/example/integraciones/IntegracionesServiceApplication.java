package com.example.integraciones;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Servicio de Integraciones.
 *
 * Simula integraciones con sistemas externos:
 * - Registro Civil
 * - Hacienda
 * - Catastro
 *
 * Consume SOLICITUD_APROBADA y publica INTEGRACION_COMPLETADA
 */
@SpringBootApplication
public class IntegracionesServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(IntegracionesServiceApplication.class, args);
    }
}
