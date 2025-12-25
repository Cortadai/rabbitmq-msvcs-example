package com.example.notificaciones;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Servicio de Notificaciones.
 *
 * Consume eventos de solicitudes y simula envio de email/SMS.
 * Bindings: solicitud.*, documento.generado
 */
@SpringBootApplication
public class NotificacionesServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotificacionesServiceApplication.class, args);
    }
}
