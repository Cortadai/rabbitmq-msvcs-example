package com.example.solicitudes.service;

import com.example.common.dto.CrearSolicitudRequest;
import com.example.common.dto.SolicitudDTO;
import com.example.common.dto.ValidacionResultDTO;
import com.example.common.events.EventType;
import com.example.common.events.SolicitudEvent;
import com.example.solicitudes.client.ValidacionClient;
import com.example.solicitudes.publisher.EventPublisher;
import com.example.solicitudes.repository.SolicitudRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Servicio principal que orquesta el flujo de solicitudes.
 */
@Service
public class SolicitudesService {

    private static final Logger log = LoggerFactory.getLogger(SolicitudesService.class);

    private final SolicitudRepository repository;
    private final ValidacionClient validacionClient;
    private final EventPublisher eventPublisher;

    public SolicitudesService(SolicitudRepository repository,
                              ValidacionClient validacionClient,
                              EventPublisher eventPublisher) {
        this.repository = repository;
        this.validacionClient = validacionClient;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Crea una nueva solicitud con el flujo completo:
     * 1. Crea la solicitud
     * 2. Publica evento CREADA
     * 3. Valida sincronamente con validacion-service
     * 4. Actualiza estado y publica eventos correspondientes
     */
    public SolicitudDTO crear(CrearSolicitudRequest request) {
        log.info("[SERVICE] Creando nueva solicitud para: {}", request.solicitante());

        // 1. Crear DTO con estado PENDIENTE
        SolicitudDTO solicitud = SolicitudDTO.crear(
                request.solicitante(),
                request.email(),
                request.telefono(),
                request.tipo(),
                request.descripcion()
        );

        // 2. Guardar
        repository.save(solicitud);
        log.info("[SERVICE] Solicitud guardada: {}", solicitud.id());

        // 3. Publicar evento CREADA
        eventPublisher.publish(SolicitudEvent.of(EventType.SOLICITUD_CREADA, solicitud));

        // 4. Validar sincronamente via Feign
        log.info("[SERVICE] Llamando a validacion-service...");
        ValidacionResultDTO resultado = validacionClient.validar(solicitud);
        log.info("[SERVICE] Resultado validacion: valido={}, recomendacion={}",
                resultado.valido(), resultado.recomendacion());

        // 5. Actualizar estado segun validacion
        if (resultado.valido()) {
            solicitud = solicitud.withEstado("VALIDADA");
            repository.save(solicitud);
            eventPublisher.publish(SolicitudEvent.of(EventType.SOLICITUD_VALIDADA, solicitud));

            // Auto-aprobar si la recomendacion es APROBAR
            if ("APROBAR".equals(resultado.recomendacion())) {
                solicitud = solicitud.withEstado("APROBADA");
                repository.save(solicitud);
                eventPublisher.publish(SolicitudEvent.of(EventType.SOLICITUD_APROBADA, solicitud));
                log.info("[SERVICE] Solicitud auto-aprobada: {}", solicitud.id());
            } else {
                log.info("[SERVICE] Solicitud requiere revision manual: {}", solicitud.id());
            }
        } else {
            solicitud = solicitud.withEstado("RECHAZADA");
            repository.save(solicitud);
            String motivo = String.join(", ", resultado.errores());
            eventPublisher.publish(SolicitudEvent.rechazo(solicitud, motivo));
            log.info("[SERVICE] Solicitud rechazada: {} - {}", solicitud.id(), motivo);
        }

        return solicitud;
    }

    /**
     * Obtiene todas las solicitudes.
     */
    public List<SolicitudDTO> listar() {
        return repository.findAll();
    }

    /**
     * Busca una solicitud por ID.
     */
    public Optional<SolicitudDTO> buscarPorId(String id) {
        return repository.findById(id);
    }

    /**
     * Aprueba manualmente una solicitud en estado VALIDADA.
     */
    public Optional<SolicitudDTO> aprobar(String id) {
        return repository.findById(id)
                .filter(s -> "VALIDADA".equals(s.estado()))
                .map(solicitud -> {
                    SolicitudDTO aprobada = solicitud.withEstado("APROBADA");
                    repository.save(aprobada);
                    eventPublisher.publish(SolicitudEvent.of(EventType.SOLICITUD_APROBADA, aprobada));
                    log.info("[SERVICE] Solicitud aprobada manualmente: {}", id);
                    return aprobada;
                });
    }

    /**
     * Rechaza manualmente una solicitud.
     */
    public Optional<SolicitudDTO> rechazar(String id, String motivo) {
        return repository.findById(id)
                .filter(s -> !"RECHAZADA".equals(s.estado()) && !"APROBADA".equals(s.estado()))
                .map(solicitud -> {
                    SolicitudDTO rechazada = solicitud.withEstado("RECHAZADA");
                    repository.save(rechazada);
                    eventPublisher.publish(SolicitudEvent.rechazo(rechazada, motivo));
                    log.info("[SERVICE] Solicitud rechazada manualmente: {} - {}", id, motivo);
                    return rechazada;
                });
    }
}
