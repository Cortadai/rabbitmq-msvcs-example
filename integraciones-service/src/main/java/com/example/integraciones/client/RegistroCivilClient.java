package com.example.integraciones.client;

import com.example.common.dto.SolicitudDTO;
import com.example.integraciones.dto.IntegracionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Random;

/**
 * Cliente simulado para el Registro Civil.
 * Verifica datos del solicitante.
 */
@Component
public class RegistroCivilClient {

    private static final Logger log = LoggerFactory.getLogger(RegistroCivilClient.class);
    private static final String SISTEMA = "REGISTRO_CIVIL";
    private final Random random = new Random();

    public IntegracionResult verificarSolicitante(SolicitudDTO solicitud) {
        log.info("[{}] Verificando solicitante: {}", SISTEMA, solicitud.solicitante());

        long inicio = System.currentTimeMillis();

        // Simular latencia de red (100-300ms)
        simularLatencia(100, 300);

        long tiempoMs = System.currentTimeMillis() - inicio;

        // 95% de exito
        if (random.nextDouble() < 0.95) {
            String codigo = "RC-" + System.currentTimeMillis() % 100000;
            log.info("[{}] Verificacion exitosa - Codigo: {}", SISTEMA, codigo);
            return IntegracionResult.exito(
                    SISTEMA,
                    codigo,
                    "Solicitante verificado en Registro Civil",
                    tiempoMs
            );
        } else {
            log.warn("[{}] Error en verificacion", SISTEMA);
            return IntegracionResult.error(
                    SISTEMA,
                    "No se pudo verificar al solicitante",
                    tiempoMs
            );
        }
    }

    private void simularLatencia(int minMs, int maxMs) {
        try {
            Thread.sleep(minMs + random.nextInt(maxMs - minMs));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
