package com.example.integraciones.client;

import com.example.common.dto.SolicitudDTO;
import com.example.integraciones.dto.IntegracionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Random;

/**
 * Cliente simulado para Catastro.
 * Solo aplica para solicitudes tipo LICENCIA.
 */
@Component
public class CatastroClient {

    private static final Logger log = LoggerFactory.getLogger(CatastroClient.class);
    private static final String SISTEMA = "CATASTRO";
    private final Random random = new Random();

    public boolean aplica(SolicitudDTO solicitud) {
        return "LICENCIA".equalsIgnoreCase(solicitud.tipo());
    }

    public IntegracionResult consultarReferenciaCatastral(SolicitudDTO solicitud) {
        log.info("[{}] Consultando referencia catastral para solicitud: {}", SISTEMA, solicitud.id());

        long inicio = System.currentTimeMillis();

        // Simular latencia (150-400ms)
        simularLatencia(150, 400);

        long tiempoMs = System.currentTimeMillis() - inicio;

        // 98% de exito
        if (random.nextDouble() < 0.98) {
            String refCatastral = generarReferenciaCatastral();
            log.info("[{}] Consulta exitosa - Ref: {}", SISTEMA, refCatastral);
            return IntegracionResult.exito(
                    SISTEMA,
                    refCatastral,
                    "Referencia catastral obtenida correctamente",
                    tiempoMs
            );
        } else {
            log.warn("[{}] Error consultando catastro", SISTEMA);
            return IntegracionResult.error(
                    SISTEMA,
                    "No se encontro referencia catastral",
                    tiempoMs
            );
        }
    }

    private String generarReferenciaCatastral() {
        // Formato: 1234567AB1234C0001AB
        return String.format("%07d%s%04d%s%04d%s",
                random.nextInt(10000000),
                randomLetters(2),
                random.nextInt(10000),
                randomLetters(1),
                random.nextInt(10000),
                randomLetters(2));
    }

    private String randomLetters(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append((char) ('A' + random.nextInt(26)));
        }
        return sb.toString();
    }

    private void simularLatencia(int minMs, int maxMs) {
        try {
            Thread.sleep(minMs + random.nextInt(maxMs - minMs));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
