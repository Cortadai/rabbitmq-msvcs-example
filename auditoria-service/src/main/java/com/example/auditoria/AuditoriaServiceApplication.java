package com.example.auditoria;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Servicio de Auditoria.
 *
 * Consume TODOS los eventos (binding: #) y los persiste en H2.
 * Expone API REST para consultar el log de auditoria.
 */
@SpringBootApplication
public class AuditoriaServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuditoriaServiceApplication.class, args);
    }
}
