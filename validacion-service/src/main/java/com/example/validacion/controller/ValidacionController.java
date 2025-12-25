package com.example.validacion.controller;

import com.example.common.dto.SolicitudDTO;
import com.example.common.dto.ValidacionResultDTO;
import com.example.validacion.service.ValidacionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller REST para validacion de solicitudes.
 * Consumido por solicitudes-service via Feign.
 */
@RestController
@RequestMapping("/api/validacion")
public class ValidacionController {

    private static final Logger log = LoggerFactory.getLogger(ValidacionController.class);

    private final ValidacionService validacionService;

    public ValidacionController(ValidacionService validacionService) {
        this.validacionService = validacionService;
    }

    /**
     * Valida una solicitud.
     *
     * @param solicitud La solicitud a validar
     * @return Resultado de la validacion
     */
    @PostMapping("/validar")
    public ResponseEntity<ValidacionResultDTO> validar(@RequestBody SolicitudDTO solicitud) {
        log.info("[CONTROLLER] POST /api/validacion/validar - solicitudId: {}", solicitud.id());

        ValidacionResultDTO resultado = validacionService.validar(solicitud);

        return ResponseEntity.ok(resultado);
    }
}
