# TODO - POC Microservicios

Lista de tareas para implementar gradualmente el POC.

---

## Fase 1: Infraestructura Base - COMPLETADA

### 1.1 Estructura del Proyecto
- [x] Crear POM padre multi-modulo
- [x] Crear modulo `common`
  - [x] pom.xml con dependencias compartidas
  - [x] EventType.java (enum)
  - [x] SolicitudDTO.java (record)
  - [x] SolicitudEvent.java (record)
  - [x] ValidacionResultDTO.java (record)
  - [x] RabbitConstants.java (constantes)

### 1.2 Eureka Server
- [x] Crear modulo `eureka-server`
- [x] pom.xml con spring-cloud-starter-netflix-eureka-server
- [x] EurekaServerApplication.java con @EnableEurekaServer
- [x] application.yml configuracion
- [x] Dockerfile

### 1.3 API Gateway
- [x] Crear modulo `api-gateway`
- [x] pom.xml con spring-cloud-starter-gateway
- [x] GatewayApplication.java
- [x] application.yml con rutas
- [x] Dockerfile

### 1.4 Docker Compose Base
- [x] docker-compose.yml con:
  - [x] RabbitMQ
  - [x] Eureka Server
  - [x] API Gateway
  - [x] Network compartida
- [x] Verificar que Eureka arranca correctamente
- [x] Verificar que Gateway se registra en Eureka

---

## Fase 2: Servicios Core (Feign) - COMPLETADA

### 2.1 Validacion Service
- [x] Crear modulo `validacion-service`
- [x] pom.xml
- [x] ValidacionServiceApplication.java
- [x] ValidacionController.java
  - [x] POST /api/validacion/validar
- [x] ValidacionService.java (reglas de negocio)
- [x] application.yml
- [x] Dockerfile
- [x] Agregar al docker-compose.yml
- [x] Probar endpoint directamente

### 2.2 Solicitudes Service
- [x] Crear modulo `solicitudes-service`
- [x] pom.xml con spring-cloud-starter-openfeign
- [x] SolicitudesServiceApplication.java con @EnableFeignClients
- [x] ValidacionClient.java (Feign client)
- [x] SolicitudesController.java
  - [x] POST /api/solicitudes
  - [x] GET /api/solicitudes
  - [x] GET /api/solicitudes/{id}
- [x] SolicitudesService.java
- [x] SolicitudRepository.java (en memoria)
- [x] RabbitConfig.java (exchange, publisher)
- [x] EventPublisher.java
- [x] application.yml
- [x] Dockerfile
- [x] Agregar al docker-compose.yml

### 2.3 Pruebas Fase 2
- [x] Probar flujo: Gateway -> Solicitudes -> Validacion
- [x] Verificar eventos en RabbitMQ Management
- [x] Verificar servicios registrados en Eureka

---

## Fase 3: Consumers Basicos - COMPLETADA

### 3.1 Auditoria Service
- [x] Crear modulo `auditoria-service`
- [x] pom.xml con spring-boot-starter-data-jpa, h2
- [x] AuditoriaServiceApplication.java
- [x] AuditEntry.java (Entity)
- [x] AuditRepository.java
- [x] AuditListener.java (binding: #)
- [x] AuditoriaController.java
  - [x] GET /api/auditoria
  - [x] GET /api/auditoria/solicitud/{id}
  - [x] GET /api/auditoria/tipo/{type}
- [x] RabbitConfig.java (queue, binding)
- [x] application.yml
- [x] Dockerfile
- [x] Agregar al docker-compose.yml

### 3.2 Notificaciones Service
- [x] Crear modulo `notificaciones-service`
- [x] pom.xml
- [x] NotificacionesServiceApplication.java
- [x] NotificacionesListener.java (binding: solicitud.*, documento.generado)
- [x] EmailSimulator.java
- [x] SmsSimulator.java
- [x] RabbitConfig.java
- [x] application.yml
- [x] Dockerfile
- [x] Agregar al docker-compose.yml

### 3.3 Documentos Service
- [x] Crear modulo `documentos-service`
- [x] pom.xml
- [x] DocumentosServiceApplication.java
- [x] DocumentosListener.java (binding: solicitud.aprobada)
- [x] PdfSimulator.java (DocumentoGenerator.java)
- [x] EventPublisher.java (publica documento.generado)
- [x] RabbitConfig.java
- [x] application.yml
- [x] Dockerfile
- [x] Agregar al docker-compose.yml

### 3.4 Pruebas Fase 3
- [x] Enviar solicitud valida -> ver logs en todos los consumers
- [x] Enviar solicitud invalida -> ver logs de rechazo
- [x] Consultar auditoria via API
- [x] Verificar H2 console en auditoria-service

---

## Fase 4: Integraciones - COMPLETADA

### 4.1 Integraciones Service
- [x] Crear modulo `integraciones-service`
- [x] pom.xml
- [x] IntegracionesServiceApplication.java
- [x] IntegracionesListener.java (binding: solicitud.aprobada)
- [x] ExternalSystemSimulator.java (APIs: Registro Civil, Hacienda, Catastro)
- [x] IntegracionEventPublisher.java (publica integracion.completada)
- [x] RabbitConfig.java
- [x] application.yml
- [x] Dockerfile
- [x] Agregar al docker-compose.yml

### 4.2 Pruebas Fase 4
- [x] Verificar logs de llamadas API simuladas
- [x] Verificar evento integracion.completada publicado
- [x] Flujo completo end-to-end funcionando

---

## Fase 5: Zipkin (Tracing Distribuido) - COMPLETADA

### 5.1 Agregar Zipkin a Docker Compose
- [x] Agregar servicio zipkin al docker-compose.yml
- [x] Verificar que Zipkin arranca en http://localhost:9411

### 5.2 Configurar Servicios para Tracing
- [x] Agregar dependencias a cada servicio:
  - [x] micrometer-tracing-bridge-brave
  - [x] zipkin-reporter-brave
- [x] Configurar application.yml de cada servicio:
  - [x] management.zipkin.tracing.endpoint
  - [x] management.tracing.sampling.probability

### 5.3 Actualizar Servicios
- [x] api-gateway: agregar tracing
- [x] solicitudes-service: agregar tracing
- [x] validacion-service: agregar tracing
- [x] auditoria-service: agregar tracing
- [x] notificaciones-service: agregar tracing
- [x] documentos-service: agregar tracing
- [x] integraciones-service: agregar tracing

### 5.4 Pruebas Fase 5
- [x] Enviar solicitud
- [x] Ver trace completo en Zipkin
- [x] Verificar spans de Feign calls
- [x] Verificar spans de RabbitMQ

---

## Fase 6: Prometheus + Grafana - COMPLETADA

### 6.1 Configurar Prometheus
- [x] Crear directorio observability/prometheus/
- [x] Crear prometheus.yml con scrape_configs
- [x] Agregar servicio prometheus al docker-compose.yml
- [x] Verificar en http://localhost:9090

### 6.2 Configurar Grafana
- [x] Crear directorio observability/grafana/provisioning/
- [x] Crear datasources.yml (Prometheus)
- [x] Crear dashboard microservices.json
- [x] Agregar servicio grafana al docker-compose.yml
- [x] Verificar en http://localhost:3000

### 6.3 Exponer Metricas en Servicios
- [x] Agregar dependencia micrometer-registry-prometheus a cada servicio
- [x] Configurar management.endpoints en application.yml
- [x] Agregar tags de aplicacion

### 6.4 Actualizar Servicios
- [x] api-gateway: exponer /actuator/prometheus
- [x] solicitudes-service: exponer metricas
- [x] validacion-service: exponer metricas
- [x] auditoria-service: exponer metricas
- [x] notificaciones-service: exponer metricas
- [x] documentos-service: exponer metricas
- [x] integraciones-service: exponer metricas

### 6.5 Pruebas Fase 6
- [x] Verificar metricas en Prometheus
- [x] Ver dashboard en Grafana
- [x] Generar carga y ver metricas en tiempo real

---

## Fase 6.5: Logs Centralizados (Loki + Promtail) - COMPLETADA

### 6.5.1 Configurar Loki
- [x] Crear directorio observability/loki/
- [x] Crear loki-config.yml
- [x] Agregar servicio loki al docker-compose.yml
- [x] Verificar en http://localhost:3100/ready

### 6.5.2 Configurar Promtail
- [x] Crear directorio observability/promtail/
- [x] Crear promtail-config.yml con docker_sd_configs
- [x] Agregar servicio promtail al docker-compose.yml
- [x] Montar docker socket para descubrir contenedores

### 6.5.3 Integrar con Grafana
- [x] Agregar Loki como datasource
- [x] Configurar correlacion con Zipkin (traceId)
- [x] Crear dashboard de logs (logs-dashboard.json)

### 6.5.4 Pruebas Fase 6.5
- [x] Verificar logs en Grafana
- [x] Buscar por servicio
- [x] Verificar correlacion logs -> traces

---

## Fase 7: Resiliencia (DLQ + Retry) - COMPLETADA

### 7.1 Dead Letter Queue
- [x] Configurar DLX exchange en RabbitConstants
- [x] Configurar DLQ queue
- [x] Agregar x-dead-letter-exchange a colas principales
- [x] Crear DlqListener para monitorear mensajes fallidos
- [x] Crear Parking Lot Queue para mensajes irrecuperables

### 7.2 Retry con Backoff
- [x] Agregar spring-retry a consumers
- [x] Configurar RetryTemplate con backoff exponencial
- [x] Configurar maxAttempts (3 intentos)
- [x] Configurar SimpleRabbitListenerContainerFactory con retry interceptor

### 7.3 Pruebas Fase 7
- [x] Simular fallo en consumer (solicitante con "FAIL")
- [x] Verificar reintentos en logs
- [x] Verificar mensaje en DLQ despues de max reintentos
- [x] Verificar mensajes en Parking Lot

### 7.4 Documentacion
- [x] Crear docs/RESILIENCE.md con arquitectura y flujos

---

## Notas

- Marcar [x] cada tarea completada
- Hacer commit al final de cada fase
- Probar docker compose up --build despues de cada fase
- Documentar problemas encontrados

---

## Comandos Utiles

```bash
# Compilar todo
mvn clean package -DskipTests

# Levantar todo
docker compose up --build

# Ver logs de un servicio
docker compose logs -f solicitudes-service

# Limpiar todo
docker compose down -v

# Probar solicitud
curl -X POST http://localhost:8080/api/solicitudes \
  -H "Content-Type: application/json" \
  -d '{"solicitante":"Test","email":"test@example.com","telefono":"+34666123456","tipo":"PERMISO","descripcion":"Descripcion de prueba con mas de 20 caracteres"}'
```
