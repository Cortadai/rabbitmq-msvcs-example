package com.example.documentos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Servicio de Documentos.
 *
 * Consume SOLICITUD_APROBADA y genera PDF simulado.
 * Publica evento documento.generado cuando termina.
 */
@SpringBootApplication
public class DocumentosServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(DocumentosServiceApplication.class, args);
    }
}
