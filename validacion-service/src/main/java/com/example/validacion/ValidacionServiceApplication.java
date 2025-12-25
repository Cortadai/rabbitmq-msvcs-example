package com.example.validacion;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Servicio de Validacion.
 *
 * Valida solicitudes aplicando reglas de negocio.
 * Expone endpoint REST consumido por solicitudes-service via Feign.
 */
@SpringBootApplication
public class ValidacionServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ValidacionServiceApplication.class, args);
    }
}
