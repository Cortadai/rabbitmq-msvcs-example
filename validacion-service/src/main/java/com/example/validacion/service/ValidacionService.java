package com.example.validacion.service;

import com.example.common.dto.SolicitudDTO;
import com.example.common.dto.ValidacionResultDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Servicio que aplica reglas de validacion a solicitudes.
 */
@Service
public class ValidacionService {

    private static final Logger log = LoggerFactory.getLogger(ValidacionService.class);

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$"
    );

    private static final Pattern TELEFONO_ESPANOL_PATTERN = Pattern.compile(
            "^\\+34[6-9]\\d{8}$"
    );

    private static final List<String> TIPOS_VALIDOS = List.of(
            "LICENCIA", "PERMISO", "AUTORIZACION"
    );

    private static final int DESCRIPCION_MIN_LENGTH = 20;

    /**
     * Valida una solicitud aplicando reglas de negocio.
     *
     * @param solicitud La solicitud a validar
     * @return Resultado con validez, errores y recomendacion
     */
    public ValidacionResultDTO validar(SolicitudDTO solicitud) {
        log.info("[VALIDACION] Iniciando validacion para solicitud: {}", solicitud.id());

        List<String> errores = new ArrayList<>();

        // Regla 1: Email valido
        if (solicitud.email() == null || !EMAIL_PATTERN.matcher(solicitud.email()).matches()) {
            errores.add("Email no valido");
        }

        // Regla 2: Telefono espanol (+34...)
        if (solicitud.telefono() == null || !TELEFONO_ESPANOL_PATTERN.matcher(solicitud.telefono()).matches()) {
            errores.add("Telefono debe ser espanol (+34 seguido de 9 digitos empezando por 6-9)");
        }

        // Regla 3: Descripcion minima
        if (solicitud.descripcion() == null || solicitud.descripcion().length() < DESCRIPCION_MIN_LENGTH) {
            errores.add("Descripcion muy corta (minimo " + DESCRIPCION_MIN_LENGTH + " caracteres)");
        }

        // Regla 4: Tipo valido
        if (solicitud.tipo() == null || !TIPOS_VALIDOS.contains(solicitud.tipo().toUpperCase())) {
            errores.add("Tipo no valido. Valores permitidos: " + TIPOS_VALIDOS);
        }

        // Regla 5: Solicitante requerido
        if (solicitud.solicitante() == null || solicitud.solicitante().isBlank()) {
            errores.add("Solicitante es requerido");
        }

        boolean valido = errores.isEmpty();
        String recomendacion = determinarRecomendacion(valido, solicitud);

        log.info("[VALIDACION] Completada: {} | Valido: {} | Errores: {} | Recomendacion: {}",
                solicitud.id(), valido, errores.size(), recomendacion);

        return new ValidacionResultDTO(valido, errores, recomendacion);
    }

    /**
     * Determina la recomendacion basada en el tipo de solicitud.
     */
    private String determinarRecomendacion(boolean valido, SolicitudDTO solicitud) {
        if (!valido) {
            return "RECHAZAR";
        }

        // Las licencias requieren revision manual
        if ("LICENCIA".equalsIgnoreCase(solicitud.tipo())) {
            return "REVISION_MANUAL";
        }

        return "APROBAR";
    }
}
