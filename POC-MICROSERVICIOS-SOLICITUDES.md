# POC Microservicios - Sistema de Gestion de Solicitudes

## Vision General

POC de arquitectura de microservicios con stack Netflix (Eureka, Gateway, Feign), RabbitMQ para eventos y observabilidad completa (Zipkin, Prometheus, Grafana). Simula un sistema de gestion de solicitudes estilo administracion publica/enterprise.

**Objetivo**: Demostrar comunicacion sincrona (Feign) y asincrona (RabbitMQ) entre microservicios con patrones enterprise reales, incluyendo trazabilidad distribuida y metricas.

**Nota importante**: Las acciones como envio de emails, generacion de PDFs, llamadas a APIs externas se **simulan con logs**. No se implementa la logica real, solo el flujo y la integracion.

---

## Fases de Implementacion

| Fase | Contenido | Estado |
|------|-----------|--------|
| **Fase 1** | Infraestructura base: Eureka + Gateway + RabbitMQ | ✅ Completada |
| **Fase 2** | Servicio core: solicitudes + validacion (Feign) | ✅ Completada |
| **Fase 3** | Consumers: notificaciones + auditoria + documentos | ✅ Completada |
| **Fase 4** | Consumer: integraciones (APIs externas, webhooks) | ✅ Completada |
| **Fase 5** | Observabilidad: Zipkin (tracing distribuido) | ✅ Completada |
| **Fase 6** | Observabilidad: Prometheus + Grafana (metricas) | ✅ Completada |
| **Fase 6.5** | Logs Centralizados: Loki + Promtail | ✅ Completada |
| **Fase 7** | Resiliencia: DLQ + Retry en RabbitMQ | ✅ Completada |

---

## Stack Tecnologico

| Tecnologia | Version | Proposito |
|------------|---------|-----------|
| Java | 17+ | LTS |
| Spring Boot | 3.2+ | Framework base |
| Spring Cloud | 2023.0.x | Netflix stack |
| Eureka Server | - | Service Discovery |
| Spring Cloud Gateway | - | API Gateway |
| OpenFeign | - | Cliente HTTP declarativo |
| Spring AMQP | - | Integracion RabbitMQ |
| RabbitMQ | 3.12+ | Message broker |
| **Zipkin** | 3.x | **Tracing distribuido** |
| **Prometheus** | 2.x | **Recoleccion de metricas** |
| **Grafana** | 10.x | **Visualizacion de metricas y logs** |
| **Loki** | 3.x | **Agregacion de logs** |
| **Promtail** | 3.x | **Recolector de logs** |
| Micrometer | - | Metricas para Spring Boot |
| H2 | - | BD en memoria (auditoria) |
| Docker Compose | - | Orquestacion local |
| Maven | 3.9+ | Multi-modulo |

---

## Arquitectura

```
                            +------------------+
                            |  Eureka Server   |
                            |     :8761        |
                            +--------^---------+
                                     | registra
         +---------------------------+---------------------------+
         |                           |                           |
         |      +--------------------+--------------------+      |
         |      |                    |                    |      |
+--------+---+  |  +-----------------+-----------------+  |  +---+--------+
| API Gateway|  |  |          Servicios               |  |  | RabbitMQ   |
|   :8080    |  |  |                                   |  |  | :5672      |
+-----+------+  |  |  +---------+      +-----------+  |  |  | :15672     |
      |         |  |  |Solicitud|--Feign-|Validacion|  |  |  +-----+------+
      | REST    |  |  | :8081   |      |  :8082    |  |  |        |
      v         |  |  +----+----+      +-----------+  |  |        |
   Usuarios     |  |       |                          |  |        |
                |  |       | Publish                  |  |        |
                |  |       v                          |  |        |
                |  |  +-------------------------------------+     |
                |  |  |        solicitudes.exchange         |<----+
                |  |  +---+----------+----------+-----------+
                |  |      |          |          |
                |  |      v          v          v
                |  |  +-------+ +-------+ +-----------+ +--------------+
                |  |  |Notif. | |Docum. | | Auditoria | |Integraciones |
                |  |  |:8083  | |:8084  | |   :8085   | |    :8086     |
                |  |  +-------+ +-------+ +-----------+ +--------------+
                |  +------------------------------------------------------+
                |
                |  +--------------------------------------------------+
                |  |            OBSERVABILIDAD                        |
                |  |  +--------+    +-----------+    +---------+      |
                |  |  | Zipkin |    | Prometheus|    | Grafana |      |
                |  |  | :9411  |    |   :9090   |    |  :3000  |      |
                |  |  +--------+    +-----------+    +---------+      |
                |  +--------------------------------------------------+
                +------------------------------------------------------+
```

---

## Servicios

### Resumen

| Servicio | Puerto | Base Path | Responsabilidad |
|----------|--------|-----------|-----------------|
| eureka-server | 8761 | - | Service Discovery |
| api-gateway | 8080 | /api/** | Punto de entrada, routing |
| solicitudes-service | 8081 | /api/solicitudes | CRUD, orquestacion, publica eventos |
| validacion-service | 8082 | /api/validacion | Valida datos y reglas de negocio |
| notificaciones-service | 8083 | - | Consume eventos, simula email/SMS |
| documentos-service | 8084 | - | Consume eventos, simula generacion PDF |
| auditoria-service | 8085 | /api/auditoria | Consume eventos, persiste en H2 |
| integraciones-service | 8086 | - | Consume eventos, simula APIs/webhooks |
| **zipkin** | 9411 | - | **Tracing distribuido** |
| **prometheus** | 9090 | - | **Recoleccion metricas** |
| **grafana** | 3000 | - | **Dashboards** |
| **loki** | 3100 | - | **Agregacion de logs** |
| **promtail** | - | - | **Recolector de logs** |

---

## Estructura del Proyecto

```
poc-microservicios/
+-- docker-compose.yml
+-- pom.xml                              <- POM padre
+-- common/                              <- DTOs y eventos compartidos
|   +-- pom.xml
|   +-- src/main/java/com/example/common/
|       +-- dto/
|       |   +-- SolicitudDTO.java
|       |   +-- ValidacionResultDTO.java
|       +-- events/
|           +-- SolicitudEvent.java
|           +-- EventType.java
+-- eureka-server/
|   +-- pom.xml
|   +-- src/
+-- api-gateway/
|   +-- pom.xml
|   +-- src/
+-- solicitudes-service/
|   +-- pom.xml
|   +-- src/
+-- validacion-service/
|   +-- pom.xml
|   +-- src/
+-- notificaciones-service/
|   +-- pom.xml
|   +-- src/
+-- documentos-service/
|   +-- pom.xml
|   +-- src/
+-- auditoria-service/
|   +-- pom.xml
|   +-- src/
+-- integraciones-service/
|   +-- pom.xml
|   +-- src/
+-- observability/                       <- Configuracion observabilidad
    +-- prometheus/
    |   +-- prometheus.yml               <- Scrape config
    +-- grafana/
    |   +-- provisioning/
    |       +-- dashboards/
    |       |   +-- microservices.json   <- Dashboard metricas
    |       |   +-- logs-dashboard.json  <- Dashboard logs
    |       +-- datasources/
    |           +-- datasources.yml      <- Prometheus + Loki
    +-- loki/
    |   +-- loki-config.yml              <- Configuracion Loki
    +-- promtail/
        +-- promtail-config.yml          <- Recolector de logs
```

---

## Modulo Common

### EventType.java
```java
public enum EventType {
    SOLICITUD_CREADA,
    SOLICITUD_VALIDADA,
    SOLICITUD_RECHAZADA,
    SOLICITUD_APROBADA,
    DOCUMENTO_GENERADO
}
```

### SolicitudDTO.java
```java
public record SolicitudDTO(
    String id,
    String solicitante,
    String email,
    String telefono,
    String tipo,           // LICENCIA, PERMISO, AUTORIZACION
    String descripcion,
    String estado,         // PENDIENTE, VALIDADA, RECHAZADA, APROBADA
    Instant createdAt
) {
    public static SolicitudDTO crear(String solicitante, String email,
                                      String telefono, String tipo,
                                      String descripcion) {
        return new SolicitudDTO(
            UUID.randomUUID().toString(),
            solicitante,
            email,
            telefono,
            tipo,
            descripcion,
            "PENDIENTE",
            Instant.now()
        );
    }
}
```

### SolicitudEvent.java
```java
public record SolicitudEvent(
    String eventId,
    EventType type,
    SolicitudDTO solicitud,
    String motivo,          // Para rechazos
    String documentoUrl,    // Para documento generado
    Instant timestamp
) {
    public static SolicitudEvent of(EventType type, SolicitudDTO solicitud) {
        return new SolicitudEvent(
            UUID.randomUUID().toString(),
            type,
            solicitud,
            null,
            null,
            Instant.now()
        );
    }

    public static SolicitudEvent rechazo(SolicitudDTO solicitud, String motivo) {
        return new SolicitudEvent(
            UUID.randomUUID().toString(),
            EventType.SOLICITUD_RECHAZADA,
            solicitud,
            motivo,
            null,
            Instant.now()
        );
    }

    public static SolicitudEvent documentoGenerado(SolicitudDTO solicitud, String url) {
        return new SolicitudEvent(
            UUID.randomUUID().toString(),
            EventType.DOCUMENTO_GENERADO,
            solicitud,
            null,
            url,
            Instant.now()
        );
    }
}
```

---

## Comunicacion Sincrona: Feign

### ValidacionClient.java (en solicitudes-service)
```java
@FeignClient(name = "validacion-service")
public interface ValidacionClient {

    @PostMapping("/api/validacion/validar")
    ValidacionResultDTO validar(@RequestBody SolicitudDTO solicitud);
}
```

### ValidacionResultDTO.java
```java
public record ValidacionResultDTO(
    boolean valido,
    List<String> errores,
    String recomendacion    // APROBAR, RECHAZAR, REVISION_MANUAL
) {}
```

### Flujo sincrono
```
POST /api/solicitudes
    |
    v
SolicitudesController
    |
    +---> Guarda solicitud (estado: PENDIENTE)
    |
    +---> Feign call ---> ValidacionService.validar()
    |                         |
    |                         v
    |                   Valida reglas de negocio
    |                         |
    |    <-- respuesta <------+
    |
    +---> Actualiza estado segun validacion
    |
    +---> Publica evento a RabbitMQ
```

---

## Comunicacion Asincrona: RabbitMQ

### Exchange y Colas

```java
// Exchange principal (Topic)
public static final String SOLICITUDES_EXCHANGE = "solicitudes.exchange";

// Colas por servicio
public static final String NOTIFICACIONES_QUEUE = "notificaciones.queue";
public static final String DOCUMENTOS_QUEUE = "documentos.queue";
public static final String AUDITORIA_QUEUE = "auditoria.queue";
public static final String INTEGRACIONES_QUEUE = "integraciones.queue";

// Dead Letter
public static final String DLX_EXCHANGE = "solicitudes.dlx";
public static final String DLQ_QUEUE = "solicitudes.dlq";

// Routing keys
// solicitud.creada
// solicitud.validada
// solicitud.rechazada
// solicitud.aprobada
// documento.generado
```

### Bindings (quien escucha que)

| Cola | Binding Pattern | Eventos que recibe |
|------|-----------------|-------------------|
| notificaciones.queue | solicitud.* | Todos los estados |
| notificaciones.queue | documento.generado | Documento listo |
| documentos.queue | solicitud.aprobada | Solo aprobadas |
| auditoria.queue | # | TODO (wildcard) |
| integraciones.queue | solicitud.validada | Webhook a partner |
| integraciones.queue | solicitud.aprobada | API externa + webhook |

---

## Observabilidad

### Zipkin (Tracing Distribuido)

Permite seguir una solicitud a traves de todos los microservicios.

**Configuracion en cada servicio:**
```yaml
spring:
  application:
    name: solicitudes-service

management:
  tracing:
    sampling:
      probability: 1.0  # 100% de traces en desarrollo
  zipkin:
    tracing:
      endpoint: http://zipkin:9411/api/v2/spans
```

**Dependencia Maven:**
```xml
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-tracing-bridge-brave</artifactId>
</dependency>
<dependency>
    <groupId>io.zipkin.reporter2</groupId>
    <artifactId>zipkin-reporter-brave</artifactId>
</dependency>
```

**Que veras en Zipkin:**
- Trace completo de una solicitud: Gateway -> Solicitudes -> Validacion
- Spans de llamadas RabbitMQ
- Latencias entre servicios
- Errores y excepciones

### Prometheus (Metricas)

Recolecta metricas de todos los servicios.

**Configuracion en cada servicio:**
```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,info,prometheus,metrics
  endpoint:
    prometheus:
      enabled: true
  metrics:
    tags:
      application: ${spring.application.name}
```

**Dependencia Maven:**
```xml
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-registry-prometheus</artifactId>
</dependency>
```

**prometheus.yml:**
```yaml
global:
  scrape_interval: 15s

scrape_configs:
  - job_name: 'spring-boot-apps'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets:
          - 'api-gateway:8080'
          - 'solicitudes-service:8081'
          - 'validacion-service:8082'
          - 'notificaciones-service:8083'
          - 'documentos-service:8084'
          - 'auditoria-service:8085'
          - 'integraciones-service:8086'
    relabel_configs:
      - source_labels: [__address__]
        regex: '([^:]+):\d+'
        target_label: instance
        replacement: '${1}'
```

**Metricas clave:**
- `http_server_requests_seconds` - Latencia HTTP
- `jvm_memory_used_bytes` - Memoria JVM
- `rabbitmq_consumed_total` - Mensajes consumidos
- `rabbitmq_published_total` - Mensajes publicados
- Metricas custom de negocio

### Grafana (Visualizacion)

Dashboards pre-configurados.

**Dashboard incluido:**
- Request rate por servicio
- Latencia P50/P95/P99
- Errores HTTP (4xx, 5xx)
- Mensajes RabbitMQ
- JVM memory/CPU
- Traces de Zipkin embebidos

---

## Detalle por Servicio

### 1. eureka-server

Configuracion estandar de Eureka Server.

```yaml
server:
  port: 8761

eureka:
  client:
    register-with-eureka: false
    fetch-registry: false
```

### 2. api-gateway

Routing a traves de Eureka.

```yaml
server:
  port: 8080

spring:
  cloud:
    gateway:
      discovery:
        locator:
          enabled: true
          lower-case-service-id: true
      routes:
        - id: solicitudes
          uri: lb://solicitudes-service
          predicates:
            - Path=/api/solicitudes/**
        - id: auditoria
          uri: lb://auditoria-service
          predicates:
            - Path=/api/auditoria/**
```

### 3. solicitudes-service

**Responsabilidades:**
- CRUD de solicitudes
- Llama a validacion-service (Feign)
- Publica eventos a RabbitMQ

**Endpoints:**
```
POST   /api/solicitudes              -> Crear nueva
GET    /api/solicitudes              -> Listar todas
GET    /api/solicitudes/{id}         -> Obtener una
PUT    /api/solicitudes/{id}/aprobar -> Aprobar (manual)
PUT    /api/solicitudes/{id}/rechazar-> Rechazar (manual)
```

**Flujo de creacion:**
```java
public SolicitudDTO crear(CrearSolicitudRequest request) {
    // 1. Crear DTO
    SolicitudDTO solicitud = SolicitudDTO.crear(...);

    // 2. Guardar (en memoria o H2)
    repository.save(solicitud);

    // 3. Publicar evento CREADA
    eventPublisher.publish(SolicitudEvent.of(SOLICITUD_CREADA, solicitud));

    // 4. Validar sincronamente
    ValidacionResultDTO resultado = validacionClient.validar(solicitud);

    // 5. Actualizar estado segun validacion
    if (resultado.valido()) {
        solicitud = solicitud.withEstado("VALIDADA");
        eventPublisher.publish(SolicitudEvent.of(SOLICITUD_VALIDADA, solicitud));

        // Auto-aprobar si la recomendacion es APROBAR
        if ("APROBAR".equals(resultado.recomendacion())) {
            solicitud = solicitud.withEstado("APROBADA");
            eventPublisher.publish(SolicitudEvent.of(SOLICITUD_APROBADA, solicitud));
        }
    } else {
        solicitud = solicitud.withEstado("RECHAZADA");
        eventPublisher.publish(SolicitudEvent.rechazo(solicitud,
            String.join(", ", resultado.errores())));
    }

    return repository.save(solicitud);
}
```

### 4. validacion-service

**Responsabilidades:**
- Validar datos de solicitud
- Aplicar reglas de negocio
- Retornar resultado sincrono

**Reglas de ejemplo:**
```java
public ValidacionResultDTO validar(SolicitudDTO solicitud) {
    List<String> errores = new ArrayList<>();

    // Regla 1: Email valido
    if (!isValidEmail(solicitud.email())) {
        errores.add("Email no valido");
    }

    // Regla 2: Telefono espanol
    if (!solicitud.telefono().matches("^\\+34[6-9]\\d{8}$")) {
        errores.add("Telefono debe ser espanol (+34...)");
    }

    // Regla 3: Descripcion minima
    if (solicitud.descripcion().length() < 20) {
        errores.add("Descripcion muy corta (minimo 20 caracteres)");
    }

    // Regla 4: Tipos permitidos
    if (!List.of("LICENCIA", "PERMISO", "AUTORIZACION").contains(solicitud.tipo())) {
        errores.add("Tipo no valido");
    }

    boolean valido = errores.isEmpty();
    String recomendacion = valido ? "APROBAR" : "RECHAZAR";

    // Simular que algunos van a revision manual
    if (valido && solicitud.tipo().equals("LICENCIA")) {
        recomendacion = "REVISION_MANUAL";
    }

    log.info("[VALIDACION] Completada: {} | Valido: {} | Recomendacion: {}",
             solicitud.id(), valido, recomendacion);

    return new ValidacionResultDTO(valido, errores, recomendacion);
}
```

### 5. notificaciones-service

**Responsabilidades:**
- Escuchar eventos
- Simular envio de email/SMS

**Consumer:**
```java
@RabbitListener(queues = "notificaciones.queue")
public void handleEvent(SolicitudEvent event) {
    SolicitudDTO sol = event.solicitud();

    switch (event.type()) {
        case SOLICITUD_CREADA -> {
            simulateEmail(sol.email(),
                "Solicitud recibida",
                "confirmacion-solicitud",
                Map.of("id", sol.id(), "tipo", sol.tipo()));
        }
        case SOLICITUD_VALIDADA -> {
            simulateEmail(sol.email(),
                "Solicitud en proceso",
                "solicitud-en-proceso",
                Map.of("id", sol.id()));
        }
        case SOLICITUD_RECHAZADA -> {
            simulateEmail(sol.email(),
                "Solicitud rechazada",
                "solicitud-rechazada",
                Map.of("id", sol.id(), "motivo", event.motivo()));
            simulateSms(sol.telefono(),
                "Su solicitud " + sol.id() + " ha sido rechazada");
        }
        case SOLICITUD_APROBADA -> {
            simulateEmail(sol.email(),
                "Solicitud aprobada!",
                "solicitud-aprobada",
                Map.of("id", sol.id()));
            simulateSms(sol.telefono(),
                "Enhorabuena! Su solicitud " + sol.id() + " ha sido aprobada");
        }
        case DOCUMENTO_GENERADO -> {
            simulateEmail(sol.email(),
                "Documento disponible",
                "documento-disponible",
                Map.of("id", sol.id(), "url", event.documentoUrl()));
        }
    }
}
```

### 6. documentos-service

**Responsabilidades:**
- Escuchar eventos de aprobacion
- Simular generacion de PDF
- Publicar evento de documento generado

**Consumer:**
```java
@RabbitListener(queues = "documentos.queue")
public void handleAprobacion(SolicitudEvent event) {
    if (event.type() != EventType.SOLICITUD_APROBADA) return;

    SolicitudDTO sol = event.solicitud();

    // Simular tiempo de generacion
    Thread.sleep(500 + random.nextInt(500));

    String filename = String.format("%s-%s-%s.pdf",
        sol.tipo().toLowerCase(),
        sol.id().substring(0, 8),
        LocalDate.now());

    String url = "https://docs.example.com/solicitudes/" + filename;

    log.info("[DOCUMENTOS] PDF GENERADO: {} | URL: {}", filename, url);

    // Publicar evento de documento generado
    eventPublisher.publish(SolicitudEvent.documentoGenerado(sol, url));
}
```

### 7. auditoria-service

**Responsabilidades:**
- Escuchar TODOS los eventos
- Persistir en H2
- Exponer endpoint de consulta

**Entity:**
```java
@Entity
@Table(name = "audit_log")
public class AuditEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String eventId;
    private String eventType;
    private String solicitudId;
    private String solicitante;
    private String estado;
    private String detalles;
    private Instant timestamp;
    private String traceId;  // Para correlacion con Zipkin
}
```

**Endpoint:**
```
GET /api/auditoria                    -> Listar todo
GET /api/auditoria/solicitud/{id}     -> Por solicitud
GET /api/auditoria/tipo/{eventType}   -> Por tipo de evento
```

### 8. integraciones-service

**Responsabilidades:**
- Simular llamadas a APIs externas
- Simular webhooks a partners

**Consumer:**
```java
@RabbitListener(queues = "integraciones.queue")
public void handleEvent(SolicitudEvent event) {
    SolicitudDTO sol = event.solicitud();

    switch (event.type()) {
        case SOLICITUD_VALIDADA -> {
            simulateWebhook(
                "https://partner.example.com/callbacks/solicitudes",
                Map.of(
                    "event", "SOLICITUD_VALIDADA",
                    "solicitudId", sol.id(),
                    "timestamp", event.timestamp().toString()
                )
            );
        }
        case SOLICITUD_APROBADA -> {
            // Llamada a API externa
            simulateApiCall(
                "Sistema Central de Licencias",
                "POST https://api.gobierno.es/licencias/registrar",
                Map.of(
                    "solicitante", sol.solicitante(),
                    "tipo", sol.tipo(),
                    "fechaAprobacion", Instant.now().toString()
                )
            );

            // Webhook a partner
            simulateWebhook(
                "https://partner.example.com/callbacks/solicitudes",
                Map.of(
                    "event", "SOLICITUD_APROBADA",
                    "solicitudId", sol.id(),
                    "tipo", sol.tipo()
                )
            );
        }
    }
}
```

---

## Docker Compose

```yaml
version: '3.8'

services:
  # ==================== INFRAESTRUCTURA ====================

  rabbitmq:
    image: rabbitmq:3.12-management-alpine
    container_name: rabbitmq
    ports:
      - "5672:5672"
      - "15672:15672"
    environment:
      RABBITMQ_DEFAULT_USER: guest
      RABBITMQ_DEFAULT_PASS: guest
    healthcheck:
      test: rabbitmq-diagnostics -q ping
      interval: 10s
      timeout: 5s
      retries: 5
    networks:
      - microservices

  eureka-server:
    build: ./eureka-server
    container_name: eureka-server
    ports:
      - "8761:8761"
    healthcheck:
      test: curl -f http://localhost:8761/actuator/health || exit 1
      interval: 10s
      timeout: 5s
      retries: 5
    networks:
      - microservices

  # ==================== OBSERVABILIDAD ====================

  zipkin:
    image: openzipkin/zipkin:3
    container_name: zipkin
    ports:
      - "9411:9411"
    networks:
      - microservices

  prometheus:
    image: prom/prometheus:v2.48.0
    container_name: prometheus
    ports:
      - "9090:9090"
    volumes:
      - ./observability/prometheus/prometheus.yml:/etc/prometheus/prometheus.yml
    command:
      - '--config.file=/etc/prometheus/prometheus.yml'
      - '--storage.tsdb.path=/prometheus'
      - '--web.enable-lifecycle'
    networks:
      - microservices

  grafana:
    image: grafana/grafana:10.2.0
    container_name: grafana
    ports:
      - "3000:3000"
    environment:
      - GF_SECURITY_ADMIN_USER=admin
      - GF_SECURITY_ADMIN_PASSWORD=admin
      - GF_USERS_ALLOW_SIGN_UP=false
    volumes:
      - ./observability/grafana/provisioning:/etc/grafana/provisioning
    depends_on:
      - prometheus
    networks:
      - microservices

  # ==================== SERVICIOS ====================

  api-gateway:
    build: ./api-gateway
    container_name: api-gateway
    ports:
      - "8080:8080"
    environment:
      EUREKA_CLIENT_SERVICEURL_DEFAULTZONE: http://eureka-server:8761/eureka
      MANAGEMENT_ZIPKIN_TRACING_ENDPOINT: http://zipkin:9411/api/v2/spans
    depends_on:
      eureka-server:
        condition: service_healthy
    networks:
      - microservices

  solicitudes-service:
    build: ./solicitudes-service
    container_name: solicitudes-service
    ports:
      - "8081:8081"
    environment:
      EUREKA_CLIENT_SERVICEURL_DEFAULTZONE: http://eureka-server:8761/eureka
      SPRING_RABBITMQ_HOST: rabbitmq
      MANAGEMENT_ZIPKIN_TRACING_ENDPOINT: http://zipkin:9411/api/v2/spans
    depends_on:
      eureka-server:
        condition: service_healthy
      rabbitmq:
        condition: service_healthy
    networks:
      - microservices

  validacion-service:
    build: ./validacion-service
    container_name: validacion-service
    ports:
      - "8082:8082"
    environment:
      EUREKA_CLIENT_SERVICEURL_DEFAULTZONE: http://eureka-server:8761/eureka
      MANAGEMENT_ZIPKIN_TRACING_ENDPOINT: http://zipkin:9411/api/v2/spans
    depends_on:
      eureka-server:
        condition: service_healthy
    networks:
      - microservices

  notificaciones-service:
    build: ./notificaciones-service
    container_name: notificaciones-service
    ports:
      - "8083:8083"
    environment:
      EUREKA_CLIENT_SERVICEURL_DEFAULTZONE: http://eureka-server:8761/eureka
      SPRING_RABBITMQ_HOST: rabbitmq
      MANAGEMENT_ZIPKIN_TRACING_ENDPOINT: http://zipkin:9411/api/v2/spans
    depends_on:
      eureka-server:
        condition: service_healthy
      rabbitmq:
        condition: service_healthy
    networks:
      - microservices

  documentos-service:
    build: ./documentos-service
    container_name: documentos-service
    ports:
      - "8084:8084"
    environment:
      EUREKA_CLIENT_SERVICEURL_DEFAULTZONE: http://eureka-server:8761/eureka
      SPRING_RABBITMQ_HOST: rabbitmq
      MANAGEMENT_ZIPKIN_TRACING_ENDPOINT: http://zipkin:9411/api/v2/spans
    depends_on:
      eureka-server:
        condition: service_healthy
      rabbitmq:
        condition: service_healthy
    networks:
      - microservices

  auditoria-service:
    build: ./auditoria-service
    container_name: auditoria-service
    ports:
      - "8085:8085"
    environment:
      EUREKA_CLIENT_SERVICEURL_DEFAULTZONE: http://eureka-server:8761/eureka
      SPRING_RABBITMQ_HOST: rabbitmq
      MANAGEMENT_ZIPKIN_TRACING_ENDPOINT: http://zipkin:9411/api/v2/spans
    depends_on:
      eureka-server:
        condition: service_healthy
      rabbitmq:
        condition: service_healthy
    networks:
      - microservices

  integraciones-service:
    build: ./integraciones-service
    container_name: integraciones-service
    ports:
      - "8086:8086"
    environment:
      EUREKA_CLIENT_SERVICEURL_DEFAULTZONE: http://eureka-server:8761/eureka
      SPRING_RABBITMQ_HOST: rabbitmq
      MANAGEMENT_ZIPKIN_TRACING_ENDPOINT: http://zipkin:9411/api/v2/spans
    depends_on:
      eureka-server:
        condition: service_healthy
      rabbitmq:
        condition: service_healthy
    networks:
      - microservices

networks:
  microservices:
    driver: bridge
```

---

## Casos de Prueba

### 1. Flujo completo exitoso (Happy Path)

```bash
curl -X POST http://localhost:8080/api/solicitudes \
  -H "Content-Type: application/json" \
  -d '{
    "solicitante": "Juan Garcia",
    "email": "juan@example.com",
    "telefono": "+34666123456",
    "tipo": "PERMISO",
    "descripcion": "Solicitud de permiso para obras menores en vivienda unifamiliar"
  }'
```

**Verificar en Zipkin (http://localhost:9411):**
- Ver trace completo de la solicitud
- Spans: gateway -> solicitudes -> validacion
- Spans de RabbitMQ publish

**Verificar en Grafana (http://localhost:3000):**
- Request rate aumenta
- Latencia de la solicitud
- Mensajes RabbitMQ publicados

### 2. Consultar auditoria

```bash
# Todos los eventos
curl http://localhost:8080/api/auditoria

# Por solicitud
curl http://localhost:8080/api/auditoria/solicitud/{id}
```

### 3. Ver dashboards

| URL | Servicio | Credenciales |
|-----|----------|--------------|
| http://localhost:8761 | Eureka | - |
| http://localhost:15672 | RabbitMQ | guest/guest |
| http://localhost:9411 | Zipkin | - |
| http://localhost:9090 | Prometheus | - |
| http://localhost:3000 | Grafana | admin/admin |

---

## Notas de Implementacion

### Orden de implementacion sugerido:

1. **Fase 1**: Infraestructura
   - common (DTOs y eventos)
   - eureka-server
   - api-gateway
   - docker-compose base con RabbitMQ

2. **Fase 2**: Servicios core
   - validacion-service (solo REST)
   - solicitudes-service (Feign + RabbitMQ publisher)

3. **Fase 3**: Consumers basicos
   - auditoria-service (consumer + H2)
   - notificaciones-service (consumer)
   - documentos-service (consumer + publisher)

4. **Fase 4**: Integraciones
   - integraciones-service (consumer)

5. **Fase 5**: Zipkin
   - Agregar dependencias Micrometer/Brave
   - Configurar endpoints Zipkin
   - Verificar traces end-to-end

6. **Fase 6**: Prometheus + Grafana
   - Agregar micrometer-registry-prometheus
   - Crear prometheus.yml
   - Crear dashboard Grafana
   - Verificar metricas

7. **Fase 7**: Resiliencia
   - DLQ para mensajes fallidos
   - Retry con backoff exponencial

### Cada servicio necesita:
- Dockerfile (multi-stage build)
- application.yml con perfil docker
- Registro en Eureka
- Configuracion de Zipkin (Fase 5+)
- Endpoint Prometheus (Fase 6+)

### El modulo common debe ser dependencia de todos los servicios

### Los consumers deben declarar sus colas y bindings

### Usar @FeignClient con nombre del servicio registrado en Eureka

---

## Puertos

| Puerto | Servicio |
|--------|----------|
| 5672 | RabbitMQ AMQP |
| 15672 | RabbitMQ Management |
| 8761 | Eureka Dashboard |
| 8080 | API Gateway |
| 8081 | Solicitudes Service |
| 8082 | Validacion Service |
| 8084 | Notificaciones Service |
| 8085 | Auditoria Service |
| 8086 | Documentos Service |
| 8087 | Integraciones Service |
| 9411 | Zipkin |
| 9090 | Prometheus |
| 3000 | Grafana |
| 3100 | Loki |

---

## Referencias

- [Spring Cloud Netflix](https://spring.io/projects/spring-cloud-netflix)
- [Spring Cloud Gateway](https://spring.io/projects/spring-cloud-gateway)
- [Spring Cloud OpenFeign](https://spring.io/projects/spring-cloud-openfeign)
- [Spring AMQP](https://spring.io/projects/spring-amqp)
- [Micrometer Tracing](https://micrometer.io/docs/tracing)
- [Zipkin](https://zipkin.io/)
- [Prometheus](https://prometheus.io/)
- [Grafana](https://grafana.com/)
