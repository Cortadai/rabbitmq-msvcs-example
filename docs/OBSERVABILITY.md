# Observabilidad

## Descripcion General

El sistema implementa los **3 pilares de observabilidad**:

| Pilar | Herramienta | Descripcion |
|-------|-------------|-------------|
| **Metricas** | Prometheus + Grafana | Valores numericos a lo largo del tiempo |
| **Traces** | Zipkin | Seguimiento de requests distribuidas |
| **Logs** | Loki + Promtail | Registros textuales centralizados |

Stack completo:

- **Prometheus**: Recoleccion y almacenamiento de metricas
- **Grafana**: Visualizacion de metricas, traces y logs
- **Zipkin**: Trazabilidad distribuida (Distributed Tracing)
- **Loki**: Agregacion de logs (alternativa ligera a ELK)
- **Promtail**: Recolector de logs de contenedores Docker
- **Micrometer**: Instrumentacion de metricas y tracing

## Arquitectura de Observabilidad

```mermaid
flowchart TB
    subgraph Services["Microservicios"]
        GW[api-gateway]
        SOL[solicitudes-service]
        VAL[validacion-service]
        AUD[auditoria-service]
        NOT[notificaciones-service]
        DOC[documentos-service]
        INT[integraciones-service]
    end

    subgraph Tracing["Distributed Tracing"]
        ZIP[Zipkin :9411]
    end

    subgraph Metrics["Metricas"]
        PROM[Prometheus :9090]
    end

    subgraph Logs["Logs Centralizados"]
        LOKI[Loki :3100]
        PROMTAIL[Promtail]
    end

    subgraph Visualization["Visualizacion"]
        GRAF[Grafana :3000]
    end

    subgraph Messaging["Messaging"]
        RMQ[(RabbitMQ)]
    end

    GW -->|traces| ZIP
    SOL -->|traces| ZIP
    VAL -->|traces| ZIP
    AUD -->|traces| ZIP
    NOT -->|traces| ZIP
    DOC -->|traces| ZIP
    INT -->|traces| ZIP

    PROM -->|scrape /actuator/prometheus| GW
    PROM -->|scrape| SOL
    PROM -->|scrape| VAL
    PROM -->|scrape| AUD
    PROM -->|scrape| NOT
    PROM -->|scrape| DOC
    PROM -->|scrape| INT

    PROMTAIL -->|collect logs| GW
    PROMTAIL -->|collect logs| SOL
    PROMTAIL -->|collect logs| VAL
    PROMTAIL -->|collect logs| AUD
    PROMTAIL -->|collect logs| NOT
    PROMTAIL -->|collect logs| DOC
    PROMTAIL -->|collect logs| INT
    PROMTAIL -->|push| LOKI

    GRAF -->|query metrics| PROM
    GRAF -->|query traces| ZIP
    GRAF -->|query logs| LOKI

    SOL <-->|B3 headers| VAL
    SOL -->|trace context| RMQ
    RMQ -->|trace context| AUD
    RMQ -->|trace context| NOT
    RMQ -->|trace context| DOC
    RMQ -->|trace context| INT
```

## Acceso a Herramientas

| Herramienta | URL | Credenciales |
|-------------|-----|--------------|
| Grafana | http://localhost:3000 | admin / admin |
| Prometheus | http://localhost:9090 | - |
| Zipkin UI | http://localhost:9411 | - |
| Loki API | http://localhost:3100 | - |
| RabbitMQ Management | http://localhost:15672 | guest / guest |

---

## Metricas con Prometheus y Grafana

### Configuracion de Prometheus

Prometheus scrapea metricas de cada servicio via `/actuator/prometheus`.

Archivo `observability/prometheus/prometheus.yml`:

```yaml
global:
  scrape_interval: 15s

scrape_configs:
  - job_name: 'solicitudes-service'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets: ['solicitudes-service:8081']
```

### Metricas Disponibles

| Categoria | Metrica | Descripcion |
|-----------|---------|-------------|
| HTTP | `http_server_requests_seconds_count` | Total de requests |
| HTTP | `http_server_requests_seconds_sum` | Tiempo total de requests |
| JVM | `jvm_memory_used_bytes` | Memoria heap usada |
| JVM | `jvm_threads_live_threads` | Threads activos |
| RabbitMQ | `spring_rabbitmq_listener_seconds_count` | Mensajes consumidos |
| RabbitMQ | `spring_rabbitmq_template_seconds_count` | Mensajes publicados |

### Dashboard de Grafana

El dashboard pre-configurado incluye:

1. **Services Status**: Estado up/down de cada servicio
2. **HTTP Request Rate**: Requests por segundo
3. **HTTP Response Time**: Latencia promedio
4. **JVM Heap Memory**: Uso de memoria
5. **JVM Live Threads**: Threads activos
6. **RabbitMQ Messages**: Rate de mensajes

### Acceso al Dashboard

1. Abrir http://localhost:3000
2. Login: admin / admin
3. Ir a Dashboards > POC Microservicios > POC Microservicios Dashboard

### Queries Utiles en Prometheus

```promql
# Request rate por servicio
rate(http_server_requests_seconds_count[1m])

# Latencia promedio
rate(http_server_requests_seconds_sum[1m]) / rate(http_server_requests_seconds_count[1m])

# Memoria heap usada
jvm_memory_used_bytes{area="heap"}

# Error rate (5xx)
rate(http_server_requests_seconds_count{status=~"5.."}[1m])
```

### Dependencias Maven

```xml
<!-- Prometheus Registry -->
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-registry-prometheus</artifactId>
</dependency>
```

### Configuracion en application.yml

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,info,prometheus,metrics
  prometheus:
    metrics:
      export:
        enabled: true
```

---

## Trazabilidad Distribuida

### Propagacion de Trace IDs

El sistema propaga trace IDs automaticamente a traves de:

1. **HTTP (Feign/REST)**: Headers B3 (`X-B3-TraceId`, `X-B3-SpanId`, etc.)
2. **RabbitMQ**: Headers de mensaje con trace context

### Configuracion

Cada servicio incluye en `application.yml`:

```yaml
management:
  tracing:
    sampling:
      probability: 1.0  # 100% sampling para desarrollo
  zipkin:
    tracing:
      endpoint: ${MANAGEMENT_ZIPKIN_TRACING_ENDPOINT:http://localhost:9411/api/v2/spans}

logging:
  pattern:
    correlation: "[${spring.application.name:},%X{traceId:-},%X{spanId:-}] "
```

### Dependencias Maven

En el POM padre:

```xml
<!-- Micrometer Tracing con Brave -->
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-tracing-bridge-brave</artifactId>
</dependency>

<!-- Reporter para Zipkin -->
<dependency>
    <groupId>io.zipkin.reporter2</groupId>
    <artifactId>zipkin-reporter-brave</artifactId>
</dependency>
```

### Configuracion RabbitMQ con Observabilidad

Cada servicio configura RabbitTemplate con observacion habilitada:

```java
@Bean
public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
                                     MessageConverter jsonMessageConverter,
                                     ObservationRegistry observationRegistry) {
    RabbitTemplate template = new RabbitTemplate(connectionFactory);
    template.setMessageConverter(jsonMessageConverter);
    template.setObservationEnabled(true);  // Propaga trace context
    return template;
}

@Bean
public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
        ConnectionFactory connectionFactory,
        MessageConverter jsonMessageConverter,
        ObservationRegistry observationRegistry) {
    SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
    factory.setConnectionFactory(connectionFactory);
    factory.setMessageConverter(jsonMessageConverter);
    factory.setObservationEnabled(true);  // Extrae trace context
    return factory;
}
```

## Visualizacion de Traces

### Usando Zipkin UI

1. Abrir http://localhost:9411
2. Seleccionar servicio en el dropdown
3. Click "Run Query" para buscar traces recientes
4. Click en un trace para ver el detalle

### Anatomia de un Trace

Un trace tipico de solicitud muestra:

```
api-gateway (SERVER) -----> api-gateway (CLIENT)
                                   |
                                   v
                    solicitudes-service (SERVER)
                                   |
                    +--------------+--------------+
                    |              |              |
                    v              v              v
          validacion-service   RabbitMQ      RabbitMQ
             (SERVER)        (PRODUCER)    (PRODUCER)
                                   |              |
                    +--------------+    +---------+
                    |              |    |         |
                    v              v    v         v
              auditoria      notificaciones  documentos
              (CONSUMER)      (CONSUMER)    (CONSUMER)
```

### Ejemplo de Trace Real

```json
{
  "traceId": "694eb9371a511586eadf8dcb128006c3",
  "spans": [
    {"name": "http post", "service": "api-gateway", "kind": "SERVER"},
    {"name": "http post", "service": "api-gateway", "kind": "CLIENT"},
    {"name": "http post /api/solicitudes", "service": "solicitudes-service", "kind": "SERVER"},
    {"name": "solicitudes.exchange/solicitud.creada send", "service": "solicitudes-service", "kind": "PRODUCER"},
    {"name": "notificaciones.queue receive", "service": "notificaciones-service", "kind": "CONSUMER"},
    {"name": "auditoria.queue receive", "service": "auditoria-service", "kind": "CONSUMER"}
  ]
}
```

## Correlacion de Logs

El patron de logging incluye traceId y spanId:

```
[solicitudes-service,694eb9371a511586eadf8dcb128006c3,6d5a9aae06112962] INFO ...
```

Esto permite:
1. Buscar logs por traceId
2. Correlacionar logs entre servicios
3. Identificar el flujo completo de una request

### Buscar Logs por TraceId

```bash
# En Docker
docker logs solicitudes-service 2>&1 | grep "694eb9371a511586"

# Ver todos los servicios
docker compose logs 2>&1 | grep "694eb9371a511586"
```

## API de Zipkin

### Listar Servicios

```bash
curl http://localhost:9411/api/v2/services
```

### Obtener Traces Recientes

```bash
curl "http://localhost:9411/api/v2/traces?limit=10"
```

### Buscar por Servicio

```bash
curl "http://localhost:9411/api/v2/traces?serviceName=solicitudes-service&limit=5"
```

## Mejores Practicas

### Desarrollo

1. **Sampling 100%**: En desarrollo usar `probability: 1.0`
2. **Logs Correlacionados**: Siempre incluir pattern de correlacion
3. **Verificar Propagacion**: Revisar que todos los servicios muestran mismo traceId

### Produccion

1. **Reducir Sampling**: Usar `probability: 0.1` (10%) o menos
2. **Almacenamiento**: Configurar Zipkin con almacenamiento persistente
3. **Alertas**: Configurar alertas por latencia anormal

## Troubleshooting

### Traces No Aparecen en Zipkin

1. Verificar que Zipkin esta corriendo: `curl http://localhost:9411/health`
2. Verificar endpoint en servicio: revisar `MANAGEMENT_ZIPKIN_TRACING_ENDPOINT`
3. Verificar dependencias: `micrometer-tracing-bridge-brave` y `zipkin-reporter-brave`

### TraceId No Se Propaga

1. **HTTP**: Verificar que Feign tiene auto-instrumentacion
2. **RabbitMQ**: Verificar `setObservationEnabled(true)` en template y factory

### Logs Sin TraceId

1. Verificar pattern de logging en application.yml
2. Asegurar que la request viene desde un contexto instrumentado

---

## Logs Centralizados con Loki

### Por que Loki en lugar de ELK?

| Caracteristica | ELK Stack | Loki |
|----------------|-----------|------|
| Recursos | Alto (Elasticsearch es pesado) | Bajo (solo indexa labels) |
| Complejidad | Alta | Baja |
| Integracion Grafana | Requiere configuracion | Nativa |
| Lenguaje Query | Lucene/KQL | LogQL (similar a PromQL) |
| Ideal para | Grandes volumenes, busqueda full-text | Microservicios, Docker, Kubernetes |

### Arquitectura Loki + Promtail

```
+------------------+     +------------------+     +------------------+
|   Contenedor 1   |     |   Contenedor 2   |     |   Contenedor N   |
|  (solicitudes)   |     |   (validacion)   |     |      (...)       |
+--------+---------+     +--------+---------+     +--------+---------+
         |                        |                        |
         v                        v                        v
+--------+------------------------+------------------------+---------+
|                            Promtail                                |
|                  (Recolector de logs Docker)                       |
+------------------------------------+-------------------------------+
                                     |
                                     v
                          +----------+----------+
                          |        Loki         |
                          |  (Almacen de logs)  |
                          +----------+----------+
                                     |
                                     v
                          +----------+----------+
                          |       Grafana       |
                          |   (Visualizacion)   |
                          +---------------------+
```

### Configuracion de Loki

Archivo `observability/loki/loki-config.yml`:

```yaml
auth_enabled: false

server:
  http_listen_port: 3100

common:
  path_prefix: /tmp/loki
  storage:
    filesystem:
      chunks_directory: /tmp/loki/chunks
      rules_directory: /tmp/loki/rules
  replication_factor: 1

schema_config:
  configs:
    - from: 2020-10-24
      store: tsdb
      object_store: filesystem
      schema: v13
      index:
        prefix: index_
        period: 24h
```

### Configuracion de Promtail

Archivo `observability/promtail/promtail-config.yml`:

```yaml
server:
  http_listen_port: 9080

positions:
  filename: /tmp/positions.yaml

clients:
  - url: http://loki:3100/loki/api/v1/push

scrape_configs:
  - job_name: docker
    docker_sd_configs:
      - host: unix:///var/run/docker.sock
        refresh_interval: 5s
    relabel_configs:
      - source_labels: ['__meta_docker_container_name']
        target_label: 'container'
      - source_labels: ['__meta_docker_container_label_com_docker_compose_service']
        target_label: 'service'
```

### Queries LogQL Utiles

```logql
# Ver todos los logs de un servicio
{service="solicitudes-service"}

# Filtrar por texto
{service="solicitudes-service"} |= "ERROR"

# Buscar por traceId
{job="containerlogs"} |= "694eb9371a511586"

# Contar errores por servicio
sum by (service) (count_over_time({job="containerlogs"} |~ "ERROR" [5m]))

# Logs de solicitudes creadas
{job="containerlogs"} |~ "SOLICITUD_CREADA"

# Filtrar multiples servicios
{service=~"solicitudes-service|validacion-service"}
```

### Dashboard de Logs en Grafana

El dashboard pre-configurado incluye:

1. **Logs por Servicio**: Pie chart de distribucion
2. **Log Rate**: Volumen de logs por minuto
3. **Errores Totales**: Contador de ERROR
4. **Warnings Totales**: Contador de WARN
5. **Mensajes RabbitMQ**: Logs relacionados con messaging
6. **Solicitudes Creadas**: Contador de eventos
7. **Todos los Logs**: Vista de logs con filtro de busqueda
8. **Logs de Errores**: Solo lineas con ERROR/Exception

### Correlacion Logs <-> Traces

El datasource de Loki esta configurado para extraer traceIds y crear links a Zipkin:

```yaml
jsonData:
  derivedFields:
    - datasourceUid: zipkin
      matcherRegex: '\[([a-z\-]+),([a-f0-9]+),([a-f0-9]+)\]'
      name: TraceID
      url: '$${__value.raw}'
```

Esto permite:
1. Ver un log en Grafana
2. Click en el traceId
3. Ver el trace completo en Zipkin

### Verificar que Loki Funciona

```bash
# Verificar estado de Loki
curl http://localhost:3100/ready

# Ver labels disponibles
curl http://localhost:3100/loki/api/v1/labels

# Query simple
curl -G -s "http://localhost:3100/loki/api/v1/query" \
  --data-urlencode 'query={job="containerlogs"}' | jq

# Ver targets de Promtail
curl http://localhost:9080/targets
```

### Troubleshooting Loki

**Logs no aparecen en Grafana:**
1. Verificar que Loki esta corriendo: `curl http://localhost:3100/ready`
2. Verificar que Promtail esta corriendo y tiene targets
3. Revisar que el docker socket esta montado correctamente

**Promtail no detecta contenedores:**
1. Verificar permisos del docker socket
2. Revisar logs de Promtail: `docker logs promtail`

**Queries lentas:**
1. Usar labels para filtrar (mas eficiente)
2. Limitar el rango de tiempo
3. Evitar regex complejos en grandes volumenes
