package com.example.integraciones.service;

import com.example.common.dto.SolicitudDTO;
import com.example.integraciones.client.CatastroClient;
import com.example.integraciones.client.HaciendaClient;
import com.example.integraciones.client.RegistroCivilClient;
import com.example.integraciones.dto.IntegracionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Orquesta las llamadas a sistemas externos.
 */
@Service
public class IntegracionOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(IntegracionOrchestrator.class);

    private final RegistroCivilClient registroCivil;
    private final HaciendaClient hacienda;
    private final CatastroClient catastro;

    public IntegracionOrchestrator(RegistroCivilClient registroCivil,
                                   HaciendaClient hacienda,
                                   CatastroClient catastro) {
        this.registroCivil = registroCivil;
        this.hacienda = hacienda;
        this.catastro = catastro;
    }

    /**
     * Ejecuta todas las integraciones necesarias para una solicitud.
     */
    public IntegracionesResumen ejecutarIntegraciones(SolicitudDTO solicitud) {
        log.info("========================================");
        log.info("[ORCHESTRATOR] Iniciando integraciones para solicitud: {}", solicitud.id());
        log.info("  Tipo: {} | Solicitante: {}", solicitud.tipo(), solicitud.solicitante());
        log.info("----------------------------------------");

        long inicioTotal = System.currentTimeMillis();
        List<IntegracionResult> resultados = new ArrayList<>();

        // 1. Registro Civil (siempre)
        log.info("[ORCHESTRATOR] Paso 1/3: Registro Civil...");
        IntegracionResult rcResult = registroCivil.verificarSolicitante(solicitud);
        resultados.add(rcResult);

        // 2. Hacienda (siempre)
        log.info("[ORCHESTRATOR] Paso 2/3: Hacienda...");
        IntegracionResult hacResult = hacienda.verificarSituacionFiscal(solicitud);
        resultados.add(hacResult);

        // 3. Catastro (solo para LICENCIA)
        if (catastro.aplica(solicitud)) {
            log.info("[ORCHESTRATOR] Paso 3/3: Catastro (tipo LICENCIA)...");
            IntegracionResult catResult = catastro.consultarReferenciaCatastral(solicitud);
            resultados.add(catResult);
        } else {
            log.info("[ORCHESTRATOR] Paso 3/3: Catastro - No aplica para tipo {}", solicitud.tipo());
        }

        long tiempoTotal = System.currentTimeMillis() - inicioTotal;

        boolean todoExitoso = resultados.stream().allMatch(IntegracionResult::exitoso);
        int exitosos = (int) resultados.stream().filter(IntegracionResult::exitoso).count();
        int fallidos = resultados.size() - exitosos;

        log.info("----------------------------------------");
        log.info("[ORCHESTRATOR] Integraciones completadas");
        log.info("  Total: {} | Exitosos: {} | Fallidos: {}", resultados.size(), exitosos, fallidos);
        log.info("  Tiempo total: {} ms", tiempoTotal);
        log.info("  Estado final: {}", todoExitoso ? "COMPLETADO" : "CON_ERRORES");
        log.info("========================================");

        return new IntegracionesResumen(
                solicitud.id(),
                resultados,
                todoExitoso,
                tiempoTotal
        );
    }

    public record IntegracionesResumen(
            String solicitudId,
            List<IntegracionResult> resultados,
            boolean exitoso,
            long tiempoTotalMs
    ) {
        public String getResumenTexto() {
            StringBuilder sb = new StringBuilder();
            for (IntegracionResult r : resultados) {
                sb.append(r.sistema())
                  .append(": ")
                  .append(r.exitoso() ? "OK" : "ERROR")
                  .append(" (")
                  .append(r.tiempoMs())
                  .append("ms); ");
            }
            return sb.toString();
        }
    }
}
