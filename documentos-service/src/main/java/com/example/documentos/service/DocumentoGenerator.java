package com.example.documentos.service;

import com.example.common.dto.SolicitudDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Servicio que simula la generacion de documentos PDF.
 */
@Service
public class DocumentoGenerator {

    private static final Logger log = LoggerFactory.getLogger(DocumentoGenerator.class);

    /**
     * Simula la generacion de un PDF para la solicitud.
     * En produccion esto usaria iText, Apache PDFBox, o similar.
     *
     * @param solicitud datos de la solicitud
     * @return URL simulada del documento generado
     */
    public String generarDocumento(SolicitudDTO solicitud) {
        log.info("========================================");
        log.info("[PDF] GENERANDO DOCUMENTO");
        log.info("  Solicitud ID: {}", solicitud.id());
        log.info("  Tipo: {}", solicitud.tipo());
        log.info("  Email: {}", solicitud.email());
        log.info("----------------------------------------");

        // Simular tiempo de procesamiento
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Generar nombre de archivo simulado
        String filename = String.format("%s_%s_%s.pdf",
                solicitud.tipo().toLowerCase(),
                solicitud.id().substring(0, 8),
                UUID.randomUUID().toString().substring(0, 4));

        String documentUrl = "https://docs.example.com/generated/" + filename;

        log.info("  Documento: {}", filename);
        log.info("  URL: {}", documentUrl);
        log.info("  Estado: COMPLETADO");
        log.info("========================================");

        return documentUrl;
    }
}
