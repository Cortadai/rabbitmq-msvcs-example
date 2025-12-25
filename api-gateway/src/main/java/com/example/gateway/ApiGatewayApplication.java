package com.example.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Gateway - Punto de entrada unico para todos los microservicios.
 *
 * Rutas:
 * - /api/solicitudes/** -> solicitudes-service
 * - /api/auditoria/**   -> auditoria-service
 */
@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
