package com.example.common.config;

/**
 * Constantes de RabbitMQ compartidas entre todos los microservicios.
 */
public final class RabbitConstants {

    private RabbitConstants() {
        // Utility class
    }

    // ==================== EXCHANGES ====================

    /**
     * Exchange principal para eventos de solicitudes (Topic Exchange).
     */
    public static final String SOLICITUDES_EXCHANGE = "solicitudes.exchange";

    /**
     * Dead Letter Exchange para mensajes fallidos.
     */
    public static final String DLX_EXCHANGE = "solicitudes.dlx";

    // ==================== QUEUES ====================

    /**
     * Cola para servicio de notificaciones.
     */
    public static final String NOTIFICACIONES_QUEUE = "notificaciones.queue";

    /**
     * Cola para servicio de documentos.
     */
    public static final String DOCUMENTOS_QUEUE = "documentos.queue";

    /**
     * Cola para servicio de auditoria.
     */
    public static final String AUDITORIA_QUEUE = "auditoria.queue";

    /**
     * Cola para servicio de integraciones.
     */
    public static final String INTEGRACIONES_QUEUE = "integraciones.queue";

    /**
     * Dead Letter Queue para mensajes fallidos.
     */
    public static final String DLQ_QUEUE = "solicitudes.dlq";

    /**
     * Parking Lot Queue para mensajes que excedieron reintentos.
     */
    public static final String PARKING_LOT_QUEUE = "solicitudes.parking-lot";

    // ==================== RETRY CONFIGURATION ====================

    /**
     * Numero maximo de reintentos antes de enviar a parking lot.
     */
    public static final int MAX_RETRY_ATTEMPTS = 3;

    /**
     * Delay inicial para backoff exponencial (ms).
     */
    public static final long INITIAL_RETRY_DELAY = 1000L;

    /**
     * Multiplicador para backoff exponencial.
     */
    public static final double RETRY_MULTIPLIER = 2.0;

    /**
     * Delay maximo para backoff (ms).
     */
    public static final long MAX_RETRY_DELAY = 10000L;

    // ==================== ROUTING KEYS ====================

    /**
     * Routing key para solicitud creada.
     */
    public static final String RK_SOLICITUD_CREADA = "solicitud.creada";

    /**
     * Routing key para solicitud validada.
     */
    public static final String RK_SOLICITUD_VALIDADA = "solicitud.validada";

    /**
     * Routing key para solicitud rechazada.
     */
    public static final String RK_SOLICITUD_RECHAZADA = "solicitud.rechazada";

    /**
     * Routing key para solicitud aprobada.
     */
    public static final String RK_SOLICITUD_APROBADA = "solicitud.aprobada";

    /**
     * Routing key para documento generado.
     */
    public static final String RK_DOCUMENTO_GENERADO = "documento.generado";

    /**
     * Routing key para integracion completada.
     */
    public static final String RK_INTEGRACION_COMPLETADA = "integracion.completada";

    // ==================== BINDING PATTERNS ====================

    /**
     * Pattern para recibir todos los eventos de solicitud.
     */
    public static final String PATTERN_SOLICITUD_ALL = "solicitud.*";

    /**
     * Pattern para recibir absolutamente todo.
     */
    public static final String PATTERN_ALL = "#";
}
