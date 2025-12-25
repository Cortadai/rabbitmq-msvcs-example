package com.example.common.dto;

import java.util.List;

/**
 * Resultado de la validacion de una solicitud.
 *
 * @param valido        true si la solicitud paso todas las validaciones
 * @param errores       Lista de errores encontrados (vacia si valido=true)
 * @param recomendacion Recomendacion: APROBAR, RECHAZAR, REVISION_MANUAL
 */
public record ValidacionResultDTO(
        boolean valido,
        List<String> errores,
        String recomendacion
) {
    /**
     * Factory para resultado valido con recomendacion de aprobar.
     */
    public static ValidacionResultDTO aprobado() {
        return new ValidacionResultDTO(true, List.of(), "APROBAR");
    }

    /**
     * Factory para resultado valido con revision manual.
     */
    public static ValidacionResultDTO revisionManual() {
        return new ValidacionResultDTO(true, List.of(), "REVISION_MANUAL");
    }

    /**
     * Factory para resultado invalido con errores.
     */
    public static ValidacionResultDTO invalido(List<String> errores) {
        return new ValidacionResultDTO(false, errores, "RECHAZAR");
    }
}
