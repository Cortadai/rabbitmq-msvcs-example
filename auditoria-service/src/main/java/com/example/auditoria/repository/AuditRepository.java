package com.example.auditoria.repository;

import com.example.auditoria.entity.AuditEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositorio JPA para entradas de auditoria.
 */
@Repository
public interface AuditRepository extends JpaRepository<AuditEntry, Long> {

    /**
     * Busca entradas por ID de solicitud.
     */
    List<AuditEntry> findBySolicitudIdOrderByTimestampAsc(String solicitudId);

    /**
     * Busca entradas por tipo de evento.
     */
    List<AuditEntry> findByEventTypeOrderByTimestampDesc(String eventType);

    /**
     * Obtiene las ultimas N entradas.
     */
    List<AuditEntry> findTop100ByOrderByTimestampDesc();
}
