package com.example.auditoria.controller;

import com.example.auditoria.entity.AuditEntry;
import com.example.auditoria.repository.AuditRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controller REST para consultar el log de auditoria.
 */
@RestController
@RequestMapping("/api/auditoria")
public class AuditoriaController {

    private static final Logger log = LoggerFactory.getLogger(AuditoriaController.class);

    private final AuditRepository repository;

    public AuditoriaController(AuditRepository repository) {
        this.repository = repository;
    }

    /**
     * Lista las ultimas 100 entradas de auditoria.
     * GET /api/auditoria
     */
    @GetMapping
    public ResponseEntity<List<AuditEntry>> listar() {
        log.info("[CONTROLLER] GET /api/auditoria");
        return ResponseEntity.ok(repository.findTop100ByOrderByTimestampDesc());
    }

    /**
     * Lista eventos por solicitud.
     * GET /api/auditoria/solicitud/{id}
     */
    @GetMapping("/solicitud/{id}")
    public ResponseEntity<List<AuditEntry>> porSolicitud(@PathVariable String id) {
        log.info("[CONTROLLER] GET /api/auditoria/solicitud/{}", id);
        List<AuditEntry> entries = repository.findBySolicitudIdOrderByTimestampAsc(id);

        if (entries.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(entries);
    }

    /**
     * Lista eventos por tipo.
     * GET /api/auditoria/tipo/{eventType}
     */
    @GetMapping("/tipo/{eventType}")
    public ResponseEntity<List<AuditEntry>> porTipo(@PathVariable String eventType) {
        log.info("[CONTROLLER] GET /api/auditoria/tipo/{}", eventType);
        return ResponseEntity.ok(repository.findByEventTypeOrderByTimestampDesc(eventType));
    }

    /**
     * Cuenta total de eventos.
     * GET /api/auditoria/count
     */
    @GetMapping("/count")
    public ResponseEntity<Long> count() {
        return ResponseEntity.ok(repository.count());
    }
}
