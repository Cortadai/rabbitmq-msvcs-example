package com.example.solicitudes.client;

import com.example.common.dto.SolicitudDTO;
import com.example.common.dto.ValidacionResultDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Cliente Feign para comunicacion sincrona con validacion-service.
 *
 * El nombre "validacion-service" corresponde al spring.application.name
 * registrado en Eureka.
 */
@FeignClient(name = "validacion-service")
public interface ValidacionClient {

    /**
     * Valida una solicitud.
     *
     * @param solicitud La solicitud a validar
     * @return Resultado de la validacion
     */
    @PostMapping("/api/validacion/validar")
    ValidacionResultDTO validar(@RequestBody SolicitudDTO solicitud);
}
