# TODO - POC Microservicios

Lista de tareas para implementar gradualmente el POC.

---

## Fase 1: Infraestructura Base

### 1.1 Estructura del Proyecto
- [ ] Crear POM padre multi-modulo
- [ ] Crear modulo `common`
  - [ ] pom.xml con dependencias compartidas
  - [ ] EventType.java (enum)
  - [ ] SolicitudDTO.java (record)
  - [ ] SolicitudEvent.java (record)
  - [ ] ValidacionResultDTO.java (record)
  - [ ] RabbitConstants.java (constantes)

### 1.2 Eureka Server
- [ ] Crear modulo `eureka-server`
- [ ] pom.xml con spring-cloud-starter-netflix-eureka-server
- [ ] EurekaServerApplication.java con @EnableEurekaServer
- [ ] application.yml configuracion
- [ ] Dockerfile

### 1.3 API Gateway
- [ ] Crear modulo `api-gateway`
- [ ] pom.xml con spring-cloud-starter-gateway
- [ ] GatewayApplication.java
- [ ] application.yml con rutas
- [ ] Dockerfile

### 1.4 Docker Compose Base
- [ ] docker-compose.yml con:
  - [ ] RabbitMQ
  - [ ] Eureka Server
  - [ ] API Gateway
  - [ ] Network compartida
- [ ] Verificar que Eureka arranca correctamente
- [ ] Verificar que Gateway se registra en Eureka

---

## Fase 2: Servicios Core (Feign)

### 2.1 Validacion Service
- [ ] Crear modulo `validacion-service`
- [ ] pom.xml
- [ ] ValidacionServiceApplication.java
- [ ] ValidacionController.java
  - [ ] POST /api/validacion/validar
- [ ] ValidacionService.java (reglas de negocio)
- [ ] application.yml
- [ ] Dockerfile
- [ ] Agregar al docker-compose.yml
- [ ] Probar endpoint directamente

### 2.2 Solicitudes Service
- [ ] Crear modulo `solicitudes-service`
- [ ] pom.xml con spring-cloud-starter-openfeign
- [ ] SolicitudesServiceApplication.java con @EnableFeignClients
- [ ] ValidacionClient.java (Feign client)
- [ ] SolicitudesController.java
  - [ ] POST /api/solicitudes
  - [ ] GET /api/solicitudes
  - [ ] GET /api/solicitudes/{id}
- [ ] SolicitudesService.java
- [ ] SolicitudRepository.java (en memoria)
- [ ] RabbitConfig.java (exchange, publisher)
- [ ] EventPublisher.java
- [ ] application.yml
- [ ] Dockerfile
- [ ] Agregar al docker-compose.yml

### 2.3 Pruebas Fase 2
- [ ] Probar flujo: Gateway -> Solicitudes -> Validacion
- [ ] Verificar eventos en RabbitMQ Management
- [ ] Verificar servicios registrados en Eureka

---

## Fase 3: Consumers Basicos

### 3.1 Auditoria Service
- [ ] Crear modulo `auditoria-service`
- [ ] pom.xml con spring-boot-starter-data-jpa, h2
- [ ] AuditoriaServiceApplication.java
- [ ] AuditEntry.java (Entity)
- [ ] AuditRepository.java
- [ ] AuditListener.java (binding: #)
- [ ] AuditoriaController.java
  - [ ] GET /api/auditoria
  - [ ] GET /api/auditoria/solicitud/{id}
  - [ ] GET /api/auditoria/tipo/{type}
- [ ] RabbitConfig.java (queue, binding)
- [ ] application.yml
- [ ] Dockerfile
- [ ] Agregar al docker-compose.yml

### 3.2 Notificaciones Service
- [ ] Crear modulo `notificaciones-service`
- [ ] pom.xml
- [ ] NotificacionesServiceApplication.java
- [ ] NotificacionesListener.java (binding: solicitud.*, documento.generado)
- [ ] EmailSimulator.java
- [ ] SmsSimulator.java
- [ ] RabbitConfig.java
- [ ] application.yml
- [ ] Dockerfile
- [ ] Agregar al docker-compose.yml

### 3.3 Documentos Service
- [ ] Crear modulo `documentos-service`
- [ ] pom.xml
- [ ] DocumentosServiceApplication.java
- [ ] DocumentosListener.java (binding: solicitud.aprobada)
- [ ] PdfSimulator.java
- [ ] EventPublisher.java (publica documento.generado)
- [ ] RabbitConfig.java
- [ ] application.yml
- [ ] Dockerfile
- [ ] Agregar al docker-compose.yml

### 3.4 Pruebas Fase 3
- [ ] Enviar solicitud valida -> ver logs en todos los consumers
- [ ] Enviar solicitud invalida -> ver logs de rechazo
- [ ] Consultar auditoria via API
- [ ] Verificar H2 console en auditoria-service

---

## Fase 4: Integraciones

### 4.1 Integraciones Service
- [ ] Crear modulo `integraciones-service`
- [ ] pom.xml
- [ ] IntegracionesServiceApplication.java
- [ ] IntegracionesListener.java (bindings: solicitud.validada, solicitud.aprobada)
- [ ] ApiSimulator.java
- [ ] WebhookSimulator.java
- [ ] RabbitConfig.java
- [ ] application.yml
- [ ] Dockerfile
- [ ] Agregar al docker-compose.yml

### 4.2 Pruebas Fase 4
- [ ] Verificar logs de llamadas API simuladas
- [ ] Verificar logs de webhooks simulados
- [ ] Flujo completo end-to-end funcionando

---

## Fase 5: Zipkin (Tracing Distribuido)

### 5.1 Agregar Zipkin a Docker Compose
- [ ] Agregar servicio zipkin al docker-compose.yml
- [ ] Verificar que Zipkin arranca en http://localhost:9411

### 5.2 Configurar Servicios para Tracing
- [ ] Agregar dependencias a cada servicio:
  - [ ] micrometer-tracing-bridge-brave
  - [ ] zipkin-reporter-brave
- [ ] Configurar application.yml de cada servicio:
  - [ ] management.zipkin.tracing.endpoint
  - [ ] management.tracing.sampling.probability

### 5.3 Actualizar Servicios
- [ ] api-gateway: agregar tracing
- [ ] solicitudes-service: agregar tracing
- [ ] validacion-service: agregar tracing
- [ ] auditoria-service: agregar tracing
- [ ] notificaciones-service: agregar tracing
- [ ] documentos-service: agregar tracing
- [ ] integraciones-service: agregar tracing

### 5.4 Pruebas Fase 5
- [ ] Enviar solicitud
- [ ] Ver trace completo en Zipkin
- [ ] Verificar spans de Feign calls
- [ ] Verificar spans de RabbitMQ

---

## Fase 6: Prometheus + Grafana

### 6.1 Configurar Prometheus
- [ ] Crear directorio observability/prometheus/
- [ ] Crear prometheus.yml con scrape_configs
- [ ] Agregar servicio prometheus al docker-compose.yml
- [ ] Verificar en http://localhost:9090

### 6.2 Configurar Grafana
- [ ] Crear directorio observability/grafana/provisioning/
- [ ] Crear datasources.yml (Prometheus)
- [ ] Crear dashboard microservices.json
- [ ] Agregar servicio grafana al docker-compose.yml
- [ ] Verificar en http://localhost:3000

### 6.3 Exponer Metricas en Servicios
- [ ] Agregar dependencia micrometer-registry-prometheus a cada servicio
- [ ] Configurar management.endpoints en application.yml
- [ ] Agregar tags de aplicacion

### 6.4 Actualizar Servicios
- [ ] api-gateway: exponer /actuator/prometheus
- [ ] solicitudes-service: exponer metricas
- [ ] validacion-service: exponer metricas
- [ ] auditoria-service: exponer metricas
- [ ] notificaciones-service: exponer metricas
- [ ] documentos-service: exponer metricas
- [ ] integraciones-service: exponer metricas

### 6.5 Pruebas Fase 6
- [ ] Verificar metricas en Prometheus
- [ ] Ver dashboard en Grafana
- [ ] Generar carga y ver metricas en tiempo real

---

## Fase 7: Resiliencia (DLQ + Retry)

### 7.1 Dead Letter Queue
- [ ] Configurar DLX exchange en RabbitConstants
- [ ] Configurar DLQ queue
- [ ] Agregar x-dead-letter-exchange a colas principales
- [ ] Crear DlqListener para monitorear mensajes fallidos

### 7.2 Retry con Backoff
- [ ] Agregar spring-retry a consumers
- [ ] Configurar RetryTemplate con backoff exponencial
- [ ] Configurar maxAttempts

### 7.3 Pruebas Fase 7
- [ ] Simular fallo en consumer
- [ ] Verificar reintentos
- [ ] Verificar mensaje en DLQ despues de max reintentos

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
