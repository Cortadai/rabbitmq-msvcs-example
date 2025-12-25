package com.example.solicitudes.controller;

import com.example.common.dto.CrearSolicitudRequest;
import com.example.common.dto.SolicitudDTO;
import com.example.solicitudes.service.SolicitudesService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Controller REST para gestion de solicitudes.
 */
@RestController
@RequestMapping("/api/solicitudes")
public class SolicitudesController {

    private static final Logger log = LoggerFactory.getLogger(SolicitudesController.class);

    private final SolicitudesService solicitudesService;

    public SolicitudesController(SolicitudesService solicitudesService) {
        this.solicitudesService = solicitudesService;
    }

    /**
     * Crea una nueva solicitud.
     * POST /api/solicitudes
     */
    @PostMapping
    public ResponseEntity<SolicitudDTO> crear(@RequestBody CrearSolicitudRequest request) {
        log.info("[CONTROLLER] POST /api/solicitudes - solicitante: {}", request.solicitante());

        SolicitudDTO solicitud = solicitudesService.crear(request);

        HttpStatus status = "RECHAZADA".equals(solicitud.estado())
                ? HttpStatus.UNPROCESSABLE_ENTITY
                : HttpStatus.CREATED;

        return ResponseEntity.status(status).body(solicitud);
    }

    /**
     * Lista todas las solicitudes.
     * GET /api/solicitudes
     */
    @GetMapping
    public ResponseEntity<List<SolicitudDTO>> listar() {
        log.info("[CONTROLLER] GET /api/solicitudes");
        return ResponseEntity.ok(solicitudesService.listar());
    }

    /**
     * Obtiene una solicitud por ID.
     * GET /api/solicitudes/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<SolicitudDTO> obtener(@PathVariable String id) {
        log.info("[CONTROLLER] GET /api/solicitudes/{}", id);

        return solicitudesService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Aprueba manualmente una solicitud.
     * PUT /api/solicitudes/{id}/aprobar
     */
    @PutMapping("/{id}/aprobar")
    public ResponseEntity<SolicitudDTO> aprobar(@PathVariable String id) {
        log.info("[CONTROLLER] PUT /api/solicitudes/{}/aprobar", id);

        return solicitudesService.aprobar(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.badRequest().build());
    }

    /**
     * Rechaza manualmente una solicitud.
     * PUT /api/solicitudes/{id}/rechazar
     */
    @PutMapping("/{id}/rechazar")
    public ResponseEntity<SolicitudDTO> rechazar(@PathVariable String id,
                                                  @RequestBody Map<String, String> body) {
        log.info("[CONTROLLER] PUT /api/solicitudes/{}/rechazar", id);

        String motivo = body.getOrDefault("motivo", "Rechazado manualmente");

        return solicitudesService.rechazar(id, motivo)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.badRequest().build());
    }
}
