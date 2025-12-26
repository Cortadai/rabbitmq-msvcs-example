# Catalogo de Servicios

## Vista General

```mermaid
graph LR
    subgraph Infrastructure
        EUR[eureka-server]
        GW[api-gateway]
        RMQ[rabbitmq]
    end

    subgraph Core
        SOL[solicitudes-service]
        VAL[validacion-service]
    end

    subgraph Consumers
        AUD[auditoria-service]
        NOT[notificaciones-service]
        DOC[documentos-service]
        INT[integraciones-service]
    end

    subgraph Observability
        ZIP[zipkin]
        PROM[prometheus]
        GRAF[grafana]
        LOKI[loki]
    end

    GW --> SOL
    GW --> AUD
    SOL --> VAL
    SOL --> RMQ
    RMQ --> AUD
    RMQ --> NOT
    RMQ --> DOC
    RMQ --> INT
    DOC --> RMQ
    INT --> RMQ

    SOL -.-> ZIP
    PROM -.-> SOL
    GRAF --> PROM
    GRAF --> LOKI
```

---

## eureka-server

**Proposito**: Service Discovery - registro y descubrimiento de servicios.

| Propiedad | Valor |
|-----------|-------|
| Puerto | 8761 |
| Tecnologia | Netflix Eureka Server |
| Dependencias | spring-cloud-starter-netflix-eureka-server |

### Endpoints

| Metodo | Endpoint | Descripcion |
|--------|----------|-------------|
| GET | `/` | Dashboard web |
| GET | `/eureka/apps` | Lista de aplicaciones registradas |

### Configuracion clave

```yaml
eureka:
  client:
    register-with-eureka: false
    fetch-registry: false
```

---

## api-gateway

**Proposito**: Punto de entrada unico, routing y load balancing.

| Propiedad | Valor |
|-----------|-------|
| Puerto | 8080 |
| Tecnologia | Spring Cloud Gateway |
| Dependencias | spring-cloud-starter-gateway, eureka-client |

### Rutas configuradas

| Ruta | Destino | Descripcion |
|------|---------|-------------|
| `/api/solicitudes/**` | lb://solicitudes-service | Solicitudes API |
| `/api/auditoria/**` | lb://auditoria-service | Auditoria API |

### Configuracion clave

```yaml
spring:
  cloud:
    gateway:
      discovery:
        locator:
          enabled: true
          lower-case-service-id: true
```

---

## validacion-service

**Proposito**: Validacion de solicitudes con reglas de negocio.

| Propiedad | Valor |
|-----------|-------|
| Puerto | 8082 |
| Tipo | REST Stateless |
| Dependencias | spring-boot-starter-web, eureka-client, common |

### Endpoints

| Metodo | Endpoint | Descripcion |
|--------|----------|-------------|
| POST | `/api/validacion/validar` | Validar una solicitud |
| GET | `/api/validacion/health` | Health check |

### Reglas de Validacion

| Regla | Campo | Criterio |
|-------|-------|----------|
| R1 | email | Formato email valido |
| R2 | telefono | Formato +34 seguido de 9 digitos (6-9 inicio) |
| R3 | descripcion | Minimo 20 caracteres |
| R4 | tipo | LICENCIA, PERMISO, o AUTORIZACION |
| R5 | solicitante | No vacio |

### Logica de Recomendacion

```java
if (!valido) return "RECHAZAR";
if ("LICENCIA".equals(tipo)) return "REVISION_MANUAL";
return "APROBAR";
```

---

## solicitudes-service

**Proposito**: Orquestador principal del flujo de solicitudes.

| Propiedad | Valor |
|-----------|-------|
| Puerto | 8081 |
| Tipo | REST + Event Publisher |
| Dependencias | web, amqp, openfeign, eureka-client, common |

### Endpoints

| Metodo | Endpoint | Descripcion |
|--------|----------|-------------|
| POST | `/api/solicitudes` | Crear nueva solicitud |
| GET | `/api/solicitudes/{id}` | Obtener solicitud por ID |
| GET | `/api/solicitudes` | Listar solicitudes |

### Flujo interno

```mermaid
flowchart TD
    A[Recibir POST] --> B[Crear SolicitudDTO]
    B --> C[Publish SOLICITUD_CREADA]
    C --> D[Feign: validacion-service]
    D --> E{Resultado}
    E -->|APROBAR| F[Estado = APROBADA]
    E -->|RECHAZAR| G[Estado = RECHAZADA]
    E -->|REVISION_MANUAL| H[Estado = VALIDADA]
    F --> I[Publish SOLICITUD_VALIDADA]
    I --> J[Publish SOLICITUD_APROBADA]
    G --> K[Publish SOLICITUD_RECHAZADA]
    H --> L[Publish SOLICITUD_VALIDADA]
```

### Eventos publicados

- SOLICITUD_CREADA
- SOLICITUD_VALIDADA
- SOLICITUD_APROBADA
- SOLICITUD_RECHAZADA

---

## auditoria-service

**Proposito**: Registro persistente de todos los eventos del sistema.

| Propiedad | Valor |
|-----------|-------|
| Puerto | 8085 |
| Tipo | Event Consumer + REST |
| Base de datos | H2 (en memoria) |
| Dependencias | web, amqp, data-jpa, h2, eureka-client, common |

### Endpoints

| Metodo | Endpoint | Descripcion |
|--------|----------|-------------|
| GET | `/api/auditoria` | Listar todos los eventos |
| GET | `/api/auditoria/{id}` | Obtener evento por ID |
| GET | `/h2-console` | Consola H2 (JDBC: jdbc:h2:mem:auditoria) |

### Binding RabbitMQ

```
Pattern: # (recibe TODOS los eventos)
```

### Entidad AuditEntry

```java
@Entity
public class AuditEntry {
    Long id;
    String eventId;
    String eventType;
    String solicitudId;
    String solicitante;
    String estado;
    String detalles;
    Instant timestamp;
    Instant receivedAt;
}
```

---

## notificaciones-service

**Proposito**: Simulacion de envio de emails y SMS.

| Propiedad | Valor |
|-----------|-------|
| Puerto | 8084 |
| Tipo | Event Consumer |
| Dependencias | web, amqp, eureka-client, common |

### Bindings RabbitMQ

```
- solicitud.*
- documento.generado
- integracion.completada
```

### Notificaciones por evento

| Evento | Email | SMS |
|--------|:-----:|:---:|
| SOLICITUD_CREADA | X | |
| SOLICITUD_VALIDADA | X | |
| SOLICITUD_RECHAZADA | X | X |
| SOLICITUD_APROBADA | X | X |
| DOCUMENTO_GENERADO | X | |
| INTEGRACION_COMPLETADA | X | |

### Formato de logs

```
====================================
[EMAIL] ENVIADO
  To: juan@example.com
  Subject: Solicitud aprobada!
  Template: solicitud-aprobada
  Variables: {id=xxx}
====================================
```

---

## documentos-service

**Proposito**: Generacion simulada de documentos PDF.

| Propiedad | Valor |
|-----------|-------|
| Puerto | 8086 |
| Tipo | Event Consumer + Publisher |
| Dependencias | web, amqp, eureka-client, common |

### Binding RabbitMQ

```
- solicitud.aprobada
```

### Flujo

```mermaid
flowchart LR
    A[SOLICITUD_APROBADA] --> B[Generar PDF simulado]
    B --> C[Publish DOCUMENTO_GENERADO]
```

### Formato de URL generada

```
https://docs.example.com/generated/{tipo}_{id-corto}_{random}.pdf
```

---

## integraciones-service

**Proposito**: Integraciones simuladas con sistemas externos.

| Propiedad | Valor |
|-----------|-------|
| Puerto | 8087 |
| Tipo | Event Consumer + Publisher |
| Dependencias | web, webflux, amqp, eureka-client, common |

### Binding RabbitMQ

```
- solicitud.aprobada
```

### Sistemas externos simulados

| Sistema | Descripcion | Latencia | Tasa exito |
|---------|-------------|----------|------------|
| Registro Civil | Verificacion identidad | 100-300ms | 95% |
| Hacienda | Situacion fiscal | 200-500ms | 90% |
| Catastro | Referencia catastral | 150-400ms | 98% |

### Logica de orquestacion

```mermaid
flowchart TD
    A[SOLICITUD_APROBADA] --> B[Registro Civil]
    B --> C[Hacienda]
    C --> D{Tipo == LICENCIA?}
    D -->|Si| E[Catastro]
    D -->|No| F[Skip]
    E --> G[Publish INTEGRACION_COMPLETADA]
    F --> G
```

### Endpoints

| Metodo | Endpoint | Descripcion |
|--------|----------|-------------|
| GET | `/api/integraciones/status` | Estado de sistemas externos |

---

## common (Modulo compartido)

**Proposito**: DTOs, eventos y constantes compartidas.

### Estructura

```
common/
├── dto/
│   ├── SolicitudDTO.java
│   ├── ValidacionResultDTO.java
│   └── CrearSolicitudRequest.java
├── events/
│   ├── EventType.java
│   └── SolicitudEvent.java
└── config/
    └── RabbitConstants.java
```

### No es un servicio desplegable

Este modulo se compila como dependencia JAR para los demas servicios.

---

## Servicios de Observabilidad

### zipkin

**Proposito**: Distributed Tracing - visualizacion de traces entre servicios.

| Propiedad | Valor |
|-----------|-------|
| Puerto | 9411 |
| Imagen | openzipkin/zipkin:3 |
| Tecnologia | Zipkin Server |

### Endpoints

| Metodo | Endpoint | Descripcion |
|--------|----------|-------------|
| GET | `/` | UI de Zipkin |
| GET | `/api/v2/services` | Lista de servicios |
| GET | `/api/v2/traces` | Buscar traces |
| POST | `/api/v2/spans` | Recibir spans |

---

### prometheus

**Proposito**: Recoleccion y almacenamiento de metricas.

| Propiedad | Valor |
|-----------|-------|
| Puerto | 9090 |
| Imagen | prom/prometheus:v2.48.0 |
| Configuracion | observability/prometheus/prometheus.yml |

### Endpoints

| Metodo | Endpoint | Descripcion |
|--------|----------|-------------|
| GET | `/` | UI de Prometheus |
| GET | `/targets` | Estado de scrape targets |
| GET | `/api/v1/query` | Ejecutar query PromQL |

---

### grafana

**Proposito**: Visualizacion de metricas, traces y logs.

| Propiedad | Valor |
|-----------|-------|
| Puerto | 3000 |
| Imagen | grafana/grafana:10.2.0 |
| Credenciales | admin / admin |

### Dashboards incluidos

| Dashboard | Descripcion |
|-----------|-------------|
| Microservices Dashboard | Metricas de servicios (HTTP, JVM, RabbitMQ) |
| Logs Dashboard | Logs centralizados de todos los contenedores |

### Datasources configurados

- **Prometheus**: Metricas
- **Zipkin**: Traces
- **Loki**: Logs

---

### loki

**Proposito**: Agregacion de logs.

| Propiedad | Valor |
|-----------|-------|
| Puerto | 3100 |
| Imagen | grafana/loki:3.0.0 |
| Configuracion | observability/loki/loki-config.yml |

### Endpoints

| Metodo | Endpoint | Descripcion |
|--------|----------|-------------|
| GET | `/ready` | Health check |
| GET | `/loki/api/v1/labels` | Labels disponibles |
| GET | `/loki/api/v1/query` | Ejecutar query LogQL |

---

### promtail

**Proposito**: Recolector de logs de contenedores Docker.

| Propiedad | Valor |
|-----------|-------|
| Puerto | 9080 |
| Imagen | grafana/promtail:3.0.0 |
| Configuracion | observability/promtail/promtail-config.yml |

### Funcionamiento

1. Se conecta al Docker socket
2. Descubre automaticamente contenedores
3. Recolecta logs stdout/stderr
4. Envia a Loki con labels (service, container)

---

## Resiliencia

### DlqListener (en auditoria-service)

**Proposito**: Procesar mensajes de la Dead Letter Queue.

### Funcionamiento

1. Consume mensajes de `solicitudes.dlq`
2. Extrae informacion de headers `x-death`
3. Si `retry_count < MAX_RETRY_ATTEMPTS`: reintenta con backoff
4. Si `retry_count >= MAX_RETRY_ATTEMPTS`: envia a `solicitudes.parking-lot`

### Configuracion de Retry

| Parametro | Valor |
|-----------|-------|
| Max Attempts | 3 |
| Initial Delay | 1 segundo |
| Multiplier | 2.0 |
| Max Delay | 10 segundos |

### Backoff Pattern

```
Intento 1: espera 1s
Intento 2: espera 2s
Intento 3: espera 4s
-> Parking Lot
```
