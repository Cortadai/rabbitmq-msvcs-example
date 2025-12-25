package com.example.integraciones.client;

import com.example.common.dto.SolicitudDTO;
import com.example.integraciones.dto.IntegracionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Random;

/**
 * Cliente simulado para Hacienda.
 * Verifica situacion fiscal del solicitante.
 */
@Component
public class HaciendaClient {

    private static final Logger log = LoggerFactory.getLogger(HaciendaClient.class);
    private static final String SISTEMA = "HACIENDA";
    private final Random random = new Random();

    public IntegracionResult verificarSituacionFiscal(SolicitudDTO solicitud) {
        log.info("[{}] Consultando situacion fiscal para: {}", SISTEMA, solicitud.email());

        long inicio = System.currentTimeMillis();

        // Simular latencia (200-500ms)
        simularLatencia(200, 500);

        long tiempoMs = System.currentTimeMillis() - inicio;

        // 90% de exito
        if (random.nextDouble() < 0.90) {
            String codigo = "HAC-" + System.currentTimeMillis() % 100000;
            log.info("[{}] Consulta exitosa - Codigo: {} - Al corriente de pagos", SISTEMA, codigo);
            return IntegracionResult.exito(
                    SISTEMA,
                    codigo,
                    "Situacion fiscal correcta - Al corriente de obligaciones tributarias",
                    tiempoMs
            );
        } else {
            log.warn("[{}] Deudas pendientes detectadas", SISTEMA);
            return IntegracionResult.error(
                    SISTEMA,
                    "Existen deudas pendientes con Hacienda",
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
