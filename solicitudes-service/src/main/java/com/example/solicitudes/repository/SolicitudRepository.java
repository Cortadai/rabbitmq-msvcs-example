package com.example.solicitudes.repository;

import com.example.common.dto.SolicitudDTO;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Repositorio en memoria para solicitudes.
 * En un escenario real se usaria JPA/H2 o similar.
 */
@Repository
public class SolicitudRepository {

    private final Map<String, SolicitudDTO> solicitudes = new ConcurrentHashMap<>();

    /**
     * Guarda o actualiza una solicitud.
     */
    public SolicitudDTO save(SolicitudDTO solicitud) {
        solicitudes.put(solicitud.id(), solicitud);
        return solicitud;
    }

    /**
     * Busca una solicitud por ID.
     */
    public Optional<SolicitudDTO> findById(String id) {
        return Optional.ofNullable(solicitudes.get(id));
    }

    /**
     * Devuelve todas las solicitudes.
     */
    public List<SolicitudDTO> findAll() {
        return new ArrayList<>(solicitudes.values());
    }

    /**
     * Elimina una solicitud por ID.
     */
    public void deleteById(String id) {
        solicitudes.remove(id);
    }

    /**
     * Cuenta el total de solicitudes.
     */
    public long count() {
        return solicitudes.size();
    }
}
