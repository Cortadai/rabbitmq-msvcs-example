package com.example.solicitudes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Servicio principal de Solicitudes.
 *
 * - CRUD de solicitudes
 * - Comunicacion sincrona con validacion-service via Feign
 * - Publicacion de eventos a RabbitMQ
 */
@SpringBootApplication
@EnableFeignClients
public class SolicitudesServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(SolicitudesServiceApplication.class, args);
    }
}
