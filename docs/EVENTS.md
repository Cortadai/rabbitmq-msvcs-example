# Sistema de Eventos RabbitMQ

## Topologia de Mensajeria

```mermaid
flowchart TB
    subgraph Publishers
        SOL[solicitudes-service]
        DOC[documentos-service]
        INT[integraciones-service]
    end

    subgraph Exchange
        EXC{solicitudes.exchange<br/>Topic Exchange}
    end

    subgraph Queues
        Q_AUD[auditoria.queue]
        Q_NOT[notificaciones.queue]
        Q_DOC[documentos.queue]
        Q_INT[integraciones.queue]
    end

    subgraph Consumers
        C_AUD[auditoria-service]
        C_NOT[notificaciones-service]
        C_DOC[documentos-service]
        C_INT[integraciones-service]
    end

    SOL -->|solicitud.*| EXC
    DOC -->|documento.generado| EXC
    INT -->|integracion.completada| EXC

    EXC -->|#| Q_AUD
    EXC -->|solicitud.*| Q_NOT
    EXC -->|documento.generado| Q_NOT
    EXC -->|integracion.completada| Q_NOT
    EXC -->|solicitud.aprobada| Q_DOC
    EXC -->|solicitud.aprobada| Q_INT

    Q_AUD --> C_AUD
    Q_NOT --> C_NOT
    Q_DOC --> C_DOC
    Q_INT --> C_INT
```

## Exchange

| Nombre | Tipo | Durable | Descripcion |
|--------|------|---------|-------------|
| `solicitudes.exchange` | Topic | Si | Exchange principal para todos los eventos |
| `solicitudes.dlx` | Fanout | Si | Dead Letter Exchange para mensajes fallidos |

## Colas

### Colas Principales

| Cola | Durable | Binding Pattern | Consumer | DLX |
|------|---------|-----------------|----------|-----|
| `auditoria.queue` | Si | `#` | auditoria-service | solicitudes.dlx |
| `notificaciones.queue` | Si | `solicitud.*`, `documento.generado`, `integracion.completada` | notificaciones-service | solicitudes.dlx |
| `documentos.queue` | Si | `solicitud.aprobada` | documentos-service | solicitudes.dlx |
| `integraciones.queue` | Si | `solicitud.aprobada` | integraciones-service | solicitudes.dlx |

### Colas de Resiliencia

| Cola | Durable | Proposito | Consumer |
|------|---------|-----------|----------|
| `solicitudes.dlq` | Si | Dead Letter Queue - recibe mensajes fallidos | DlqListener (auditoria-service) |
| `solicitudes.parking-lot` | Si | Mensajes irrecuperables tras max reintentos | Revision manual |

## Routing Keys

| Routing Key | Evento | Publisher | Descripcion |
|-------------|--------|-----------|-------------|
| `solicitud.creada` | SOLICITUD_CREADA | solicitudes-service | Nueva solicitud registrada |
| `solicitud.validada` | SOLICITUD_VALIDADA | solicitudes-service | Solicitud paso validacion |
| `solicitud.rechazada` | SOLICITUD_RECHAZADA | solicitudes-service | Solicitud rechazada |
| `solicitud.aprobada` | SOLICITUD_APROBADA | solicitudes-service | Solicitud aprobada |
| `documento.generado` | DOCUMENTO_GENERADO | documentos-service | PDF generado |
| `integracion.completada` | INTEGRACION_COMPLETADA | integraciones-service | Integraciones finalizadas |

## Estructura del Evento

```java
public record SolicitudEvent(
    String eventId,           // UUID unico del evento
    EventType type,           // Tipo de evento (enum)
    SolicitudDTO solicitud,   // Datos de la solicitud
    String motivo,            // Motivo (en rechazos)
    String documentoUrl,      // URL del documento (si aplica)
    Instant timestamp         // Momento del evento
) { }
```

### Ejemplo JSON

```json
{
  "eventId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "type": "SOLICITUD_APROBADA",
  "solicitud": {
    "id": "12345678-1234-1234-1234-123456789012",
    "solicitante": "Juan Garcia",
    "email": "juan@example.com",
    "telefono": "+34666111222",
    "tipo": "PERMISO",
    "descripcion": "Solicitud de permiso...",
    "estado": "APROBADA",
    "createdAt": "2024-01-15T10:30:00Z"
  },
  "motivo": null,
  "documentoUrl": null,
  "timestamp": "2024-01-15T10:30:05Z"
}
```

## Matriz de Eventos por Servicio

| Evento | auditoria | notificaciones | documentos | integraciones |
|--------|:---------:|:--------------:|:----------:|:-------------:|
| SOLICITUD_CREADA | X | X | | |
| SOLICITUD_VALIDADA | X | X | | |
| SOLICITUD_RECHAZADA | X | X | | |
| SOLICITUD_APROBADA | X | X | X | X |
| DOCUMENTO_GENERADO | X | X | | |
| INTEGRACION_COMPLETADA | X | X | | |

## Flujo de Eventos por Escenario

### Escenario 1: Solicitud Aprobada (PERMISO/AUTORIZACION)

```mermaid
sequenceDiagram
    participant S as solicitudes-service
    participant RMQ as RabbitMQ
    participant A as auditoria
    participant N as notificaciones
    participant D as documentos
    participant I as integraciones

    Note over S: POST /api/solicitudes
    S->>RMQ: solicitud.creada
    RMQ-->>A: Persist event
    RMQ-->>N: Email confirmacion

    Note over S: Feign -> validacion-service
    S->>RMQ: solicitud.validada
    RMQ-->>A: Persist event
    RMQ-->>N: Email "en proceso"

    Note over S: Tipo != LICENCIA
    S->>RMQ: solicitud.aprobada
    RMQ-->>A: Persist event
    RMQ-->>N: Email + SMS aprobacion
    RMQ-->>D: Generar PDF
    RMQ-->>I: Iniciar integraciones

    D->>RMQ: documento.generado
    RMQ-->>A: Persist event
    RMQ-->>N: Email con URL documento

    I->>RMQ: integracion.completada
    RMQ-->>A: Persist event
    RMQ-->>N: Email integraciones OK
```

### Escenario 2: Solicitud Rechazada

```mermaid
sequenceDiagram
    participant S as solicitudes-service
    participant RMQ as RabbitMQ
    participant A as auditoria
    participant N as notificaciones

    Note over S: POST /api/solicitudes
    S->>RMQ: solicitud.creada
    RMQ-->>A: Persist event
    RMQ-->>N: Email confirmacion

    Note over S: Feign -> validacion-service (FAIL)
    S->>RMQ: solicitud.rechazada
    RMQ-->>A: Persist event (con motivo)
    RMQ-->>N: Email + SMS rechazo
```

### Escenario 3: Solicitud LICENCIA (Revision Manual)

```mermaid
sequenceDiagram
    participant S as solicitudes-service
    participant RMQ as RabbitMQ
    participant A as auditoria
    participant N as notificaciones

    Note over S: POST /api/solicitudes (tipo=LICENCIA)
    S->>RMQ: solicitud.creada
    RMQ-->>A: Persist event
    RMQ-->>N: Email confirmacion

    Note over S: Feign -> REVISION_MANUAL
    S->>RMQ: solicitud.validada
    RMQ-->>A: Persist event
    RMQ-->>N: Email "en proceso"

    Note over S: Estado = VALIDADA (no APROBADA)
    Note over S: Requiere intervencion manual
```

## Constantes de Configuracion

```java
public final class RabbitConstants {
    // Exchange
    public static final String SOLICITUDES_EXCHANGE = "solicitudes.exchange";
    public static final String DLX_EXCHANGE = "solicitudes.dlx";

    // Queues - Principales
    public static final String NOTIFICACIONES_QUEUE = "notificaciones.queue";
    public static final String DOCUMENTOS_QUEUE = "documentos.queue";
    public static final String AUDITORIA_QUEUE = "auditoria.queue";
    public static final String INTEGRACIONES_QUEUE = "integraciones.queue";

    // Queues - Resiliencia
    public static final String DLQ_QUEUE = "solicitudes.dlq";
    public static final String PARKING_LOT_QUEUE = "solicitudes.parking-lot";

    // Routing Keys
    public static final String RK_SOLICITUD_CREADA = "solicitud.creada";
    public static final String RK_SOLICITUD_VALIDADA = "solicitud.validada";
    public static final String RK_SOLICITUD_RECHAZADA = "solicitud.rechazada";
    public static final String RK_SOLICITUD_APROBADA = "solicitud.aprobada";
    public static final String RK_DOCUMENTO_GENERADO = "documento.generado";
    public static final String RK_INTEGRACION_COMPLETADA = "integracion.completada";

    // Patterns
    public static final String PATTERN_SOLICITUD_ALL = "solicitud.*";
    public static final String PATTERN_ALL = "#";

    // Retry Configuration
    public static final int MAX_RETRY_ATTEMPTS = 3;
    public static final long INITIAL_RETRY_DELAY = 1000L;  // 1 segundo
    public static final double RETRY_MULTIPLIER = 2.0;
    public static final long MAX_RETRY_DELAY = 10000L;     // 10 segundos
}
```

## Verificacion en RabbitMQ Management

Accede a http://localhost:15672 (guest/guest) para verificar:

1. **Exchanges** > `solicitudes.exchange` - Ver bindings
2. **Queues** - Ver cada cola y sus mensajes
3. **Connections** - Ver conexiones de cada servicio

### Comandos utiles

```bash
# Ver exchanges
docker exec rabbitmq rabbitmqctl list_exchanges

# Ver colas
docker exec rabbitmq rabbitmqctl list_queues

# Ver bindings
docker exec rabbitmq rabbitmqctl list_bindings
```
