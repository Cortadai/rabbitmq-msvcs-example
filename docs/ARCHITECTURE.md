# Arquitectura del Sistema

## Diagrama de Arquitectura General

```mermaid
flowchart TB
    subgraph Cliente
        C[Cliente HTTP]
    end

    subgraph Gateway["API Gateway :8080"]
        GW[Spring Cloud Gateway]
    end

    subgraph Discovery["Service Discovery"]
        EUR[Eureka Server :8761]
    end

    subgraph Core["Servicios Core"]
        SOL[solicitudes-service :8081]
        VAL[validacion-service :8082]
    end

    subgraph Messaging["Message Broker"]
        RMQ[(RabbitMQ :5672)]
        EXC{Topic Exchange}
    end

    subgraph Consumers["Event Consumers"]
        AUD[auditoria-service :8085]
        NOT[notificaciones-service :8084]
        DOC[documentos-service :8086]
        INT[integraciones-service :8087]
    end

    subgraph Observability["Observabilidad"]
        ZIP[Zipkin :9411]
        PROM[Prometheus :9090]
        GRAF[Grafana :3000]
        LOKI[Loki :3100]
    end

    subgraph Resilience["Resiliencia"]
        DLX{solicitudes.dlx}
        DLQ[solicitudes.dlq]
        PLQ[solicitudes.parking-lot]
    end

    subgraph External["Sistemas Externos Simulados"]
        RC[Registro Civil]
        HAC[Hacienda]
        CAT[Catastro]
    end

    C --> GW
    GW --> SOL
    GW --> AUD
    SOL <--> |Feign| VAL
    SOL --> RMQ
    RMQ --> EXC
    EXC --> |#| AUD
    EXC --> |solicitud.*| NOT
    EXC --> |documento.generado| NOT
    EXC --> |integracion.completada| NOT
    EXC --> |solicitud.aprobada| DOC
    EXC --> |solicitud.aprobada| INT
    DOC --> RMQ
    INT --> RMQ
    INT --> RC
    INT --> HAC
    INT --> CAT

    SOL -.-> EUR
    VAL -.-> EUR
    AUD -.-> EUR
    NOT -.-> EUR
    DOC -.-> EUR
    INT -.-> EUR
    GW -.-> EUR

    GW -.->|traces| ZIP
    SOL -.->|traces| ZIP
    VAL -.->|traces| ZIP
    AUD -.->|traces| ZIP
    NOT -.->|traces| ZIP
    DOC -.->|traces| ZIP
    INT -.->|traces| ZIP

    PROM -.->|scrape metrics| GW
    PROM -.->|scrape metrics| SOL
    PROM -.->|scrape metrics| VAL
    PROM -.->|scrape metrics| AUD
    PROM -.->|scrape metrics| NOT
    PROM -.->|scrape metrics| DOC
    PROM -.->|scrape metrics| INT

    GRAF -->|query| PROM
    GRAF -->|query| ZIP
    GRAF -->|query| LOKI

    EXC -->|failed msgs| DLX
    DLX --> DLQ
    DLQ -->|retry| EXC
    DLQ -->|max retries| PLQ
```

## Patrones de Comunicacion

### Comunicacion Sincrona (REST/Feign)

```mermaid
sequenceDiagram
    participant C as Cliente
    participant GW as API Gateway
    participant S as solicitudes-service
    participant V as validacion-service

    C->>GW: POST /api/solicitudes
    GW->>S: Forward request
    S->>S: Crear solicitud (PENDIENTE)
    S->>V: POST /api/validacion/validar (Feign)
    V->>V: Aplicar reglas de validacion
    V-->>S: ValidacionResultDTO
    S->>S: Actualizar estado
    S-->>GW: SolicitudDTO
    GW-->>C: Response JSON
```

### Comunicacion Asincrona (RabbitMQ)

```mermaid
sequenceDiagram
    participant S as solicitudes-service
    participant RMQ as RabbitMQ
    participant A as auditoria-service
    participant N as notificaciones-service
    participant D as documentos-service
    participant I as integraciones-service

    S->>RMQ: Publish SOLICITUD_CREADA
    RMQ-->>A: Consume (binding: #)
    RMQ-->>N: Consume (binding: solicitud.*)

    S->>RMQ: Publish SOLICITUD_APROBADA
    RMQ-->>A: Consume
    RMQ-->>N: Consume
    RMQ-->>D: Consume (binding: solicitud.aprobada)
    RMQ-->>I: Consume (binding: solicitud.aprobada)

    D->>RMQ: Publish DOCUMENTO_GENERADO
    RMQ-->>A: Consume
    RMQ-->>N: Consume (binding: documento.generado)

    I->>RMQ: Publish INTEGRACION_COMPLETADA
    RMQ-->>A: Consume
    RMQ-->>N: Consume (binding: integracion.completada)
```

## Capas de la Arquitectura

```mermaid
flowchart LR
    subgraph Presentation["Capa de Presentacion"]
        API[REST Controllers]
    end

    subgraph Business["Capa de Negocio"]
        SVC[Services]
        PUB[Event Publishers]
        LST[Event Listeners]
    end

    subgraph Integration["Capa de Integracion"]
        FGN[Feign Clients]
        RMQ[RabbitMQ]
        EXT[External Clients]
    end

    subgraph Persistence["Capa de Persistencia"]
        REPO[Repositories]
        H2[(H2 Database)]
    end

    API --> SVC
    SVC --> PUB
    SVC --> FGN
    LST --> SVC
    SVC --> REPO
    PUB --> RMQ
    RMQ --> LST
    FGN --> API
    EXT --> SVC
    REPO --> H2
```

## Estructura de Modulos Maven

```
poc-microservicios/
├── pom.xml                      # POM padre
├── common/                      # DTOs, eventos, constantes compartidas
├── eureka-server/               # Netflix Eureka Server
├── api-gateway/                 # Spring Cloud Gateway
├── validacion-service/          # Servicio de validacion REST
├── solicitudes-service/         # Orquestador principal + Feign + Publisher
├── auditoria-service/           # Consumer + H2 + REST
├── notificaciones-service/      # Consumer email/SMS
├── documentos-service/          # Consumer + Publisher PDF
└── integraciones-service/       # Consumer + Publisher + External Clients
```

## Flujo de Datos Completo

```mermaid
stateDiagram-v2
    [*] --> PENDIENTE: POST /api/solicitudes
    PENDIENTE --> VALIDADA: Validacion OK (Feign)
    PENDIENTE --> RECHAZADA: Validacion FAIL
    VALIDADA --> APROBADA: Tipo != LICENCIA
    VALIDADA --> REVISION_MANUAL: Tipo == LICENCIA
    APROBADA --> [*]: Documento + Integraciones
    RECHAZADA --> [*]
    REVISION_MANUAL --> [*]: Requiere intervencion

    note right of PENDIENTE: SOLICITUD_CREADA event
    note right of VALIDADA: SOLICITUD_VALIDADA event
    note right of APROBADA: SOLICITUD_APROBADA event
    note right of RECHAZADA: SOLICITUD_RECHAZADA event
```

## Decisiones de Arquitectura

### ADR-001: Topic Exchange para Eventos

**Contexto**: Necesitamos distribuir eventos a multiples consumers con diferentes intereses.

**Decision**: Usar Topic Exchange con routing keys jerarquicas.

**Consecuencias**:
- Flexibilidad en bindings (wildcards: *, #)
- Desacoplamiento entre publishers y consumers
- Escalabilidad horizontal de consumers

### ADR-002: Modulo Common Compartido

**Contexto**: DTOs y eventos deben ser consistentes entre servicios.

**Decision**: Modulo Maven `common` con DTOs, eventos y constantes.

**Consecuencias**:
- Single source of truth para contratos
- Compilacion conjunta detecta incompatibilidades
- Requiere rebuild de dependientes ante cambios

### ADR-003: Feign para Comunicacion Sincrona

**Contexto**: solicitudes-service necesita validar sincronamente.

**Decision**: OpenFeign con Eureka service discovery.

**Consecuencias**:
- Client-side load balancing automatico
- Integracion nativa con circuit breakers (futuro)
- Depende de Eureka para resolucion

### ADR-004: Event Sourcing Parcial via Auditoria

**Contexto**: Necesitamos trazabilidad completa de eventos.

**Decision**: auditoria-service consume TODOS los eventos (binding: #).

**Consecuencias**:
- Registro completo de la historia del sistema
- Query de eventos via REST
- No es event sourcing puro (no reconstruccion de estado)

### ADR-005: Observabilidad con 3 Pilares

**Contexto**: Necesitamos visibilidad completa del sistema distribuido.

**Decision**: Implementar los 3 pilares de observabilidad:
- **Traces**: Zipkin con Micrometer Tracing
- **Metricas**: Prometheus + Grafana
- **Logs**: Loki + Promtail

**Consecuencias**:
- Trazabilidad end-to-end de requests
- Metricas en tiempo real de todos los servicios
- Logs centralizados con correlacion via traceId
- Dashboards unificados en Grafana

### ADR-006: Resiliencia con DLQ y Parking Lot

**Contexto**: Los mensajes pueden fallar en el procesamiento.

**Decision**: Implementar patron Dead Letter Queue con:
- DLX (Fanout Exchange) para mensajes fallidos
- DLQ para reintentos con backoff exponencial
- Parking Lot para mensajes irrecuperables

**Consecuencias**:
- Mensajes no se pierden ante fallos
- Reintentos automaticos (3 intentos, backoff 1s->2s->4s)
- Mensajes irrecuperables quedan en parking lot para revision manual
- Requiere monitoreo de DLQ y parking lot
