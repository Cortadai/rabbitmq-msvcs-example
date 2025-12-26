# POC Microservicios

> Proof of Concept de arquitectura de microservicios con Spring Cloud, RabbitMQ y Event-Driven Architecture.

## Vision General

Este proyecto demuestra una arquitectura de microservicios completa para un sistema de gestion de solicitudes administrativas. Implementa patrones de comunicacion sincrona (REST/Feign) y asincrona (RabbitMQ), service discovery, API gateway, y procesamiento de eventos.

## Stack Tecnologico

| Tecnologia | Version | Proposito |
|------------|---------|-----------|
| Java | 17 | Lenguaje base |
| Spring Boot | 3.2.1 | Framework de aplicacion |
| Spring Cloud | 2023.0.0 | Microservicios |
| Netflix Eureka | - | Service Discovery |
| Spring Cloud Gateway | - | API Gateway |
| OpenFeign | - | Cliente HTTP declarativo |
| RabbitMQ | 3.12 | Message Broker |
| Zipkin | 3 | Distributed Tracing |
| Prometheus | 2.48 | Recoleccion de metricas |
| Grafana | 10.2 | Visualizacion de metricas |
| Micrometer | 1.2.2 | Instrumentacion |
| Loki | 3.0 | Agregacion de logs |
| Promtail | 3.0 | Recolector de logs Docker |
| H2 Database | - | Base de datos embebida |
| Docker Compose | - | Orquestacion de contenedores |

## Arquitectura de Alto Nivel

```
                                    +------------------+
                                    |   API Gateway    |
                                    |     :8080        |
                                    +--------+---------+
                                             |
              +------------------------------+------------------------------+
              |                              |                              |
    +---------v---------+          +---------v---------+          +---------v---------+
    | solicitudes-svc   |   Feign  | validacion-svc    |          | auditoria-svc     |
    |      :8081        +--------->|      :8082        |          |      :8085        |
    +---------+---------+          +-------------------+          +---------^---------+
              |                                                             |
              | Publish                                                     | Subscribe (#)
              v                                                             |
    +---------+---------+                                         +---------+---------+
    |     RabbitMQ      +-----------------------------------------+  Topic Exchange   |
    |   :5672/:15672    |                                         | solicitudes.exch  |
    +---------+---------+                                         +-------------------+
              |                                                             ^
              +------------------+------------------+------------------+----+
              |                  |                  |                  |
    +---------v------+ +---------v------+ +---------v------+ +---------v------+
    | notificaciones | | documentos-svc | | integraciones  | |   auditoria    |
    |     :8084      | |     :8086      | |     :8087      | |     :8085      |
    +----------------+ +----------------+ +----------------+ +----------------+
```

## Quick Start

### Prerequisitos

- Java 17+
- Maven 3.8+
- Docker & Docker Compose

### Arranque Rapido

```bash
# 1. Clonar y compilar
cd poc-microservicios
mvn clean package -DskipTests

# 2. Levantar todo con Docker
docker compose up --build -d

# 3. Esperar ~45 segundos para registro en Eureka

# 4. Verificar servicios
curl http://localhost:8761/eureka/apps

# 5. Probar una solicitud
curl -X POST http://localhost:8080/api/solicitudes \
  -H "Content-Type: application/json" \
  -d '{
    "solicitante": "Juan Garcia",
    "email": "juan@example.com",
    "telefono": "+34666111222",
    "tipo": "PERMISO",
    "descripcion": "Solicitud de permiso de obras menores"
  }'
```

## Servicios

| Servicio | Puerto | Descripcion |
|----------|--------|-------------|
| eureka-server | 8761 | Service Discovery |
| api-gateway | 8080 | Gateway y routing |
| solicitudes-service | 8081 | Orquestador principal |
| validacion-service | 8082 | Validacion de solicitudes |
| notificaciones-service | 8084 | Email/SMS simulado |
| auditoria-service | 8085 | Registro de eventos (H2) |
| documentos-service | 8086 | Generacion de PDFs |
| integraciones-service | 8087 | Integraciones externas |

## Documentacion

- [Arquitectura Detallada](./ARCHITECTURE.md)
- [Sistema de Eventos](./EVENTS.md)
- [Catalogo de Servicios](./SERVICES.md)
- [Guia de Arranque](./GETTING-STARTED.md)
- [Guia de Pruebas](./TESTING-GUIDE.md)
- [Observabilidad (Traces, Metricas, Logs)](./OBSERVABILITY.md)
- [Resiliencia (DLQ, Retry, Parking Lot)](./RESILIENCE.md)

## URLs Utiles

| Recurso | URL | Credenciales |
|---------|-----|--------------|
| Eureka Dashboard | http://localhost:8761 | - |
| RabbitMQ Management | http://localhost:15672 | guest/guest |
| API Gateway | http://localhost:8080 | - |
| Zipkin UI | http://localhost:9411 | - |
| Prometheus | http://localhost:9090 | - |
| Grafana | http://localhost:3000 | admin/admin |
| Loki API | http://localhost:3100 | - |
| H2 Console (Auditoria) | http://localhost:8085/h2-console | - |

## Fases del Proyecto

- [x] **Fase 1**: Infraestructura base (Eureka, Gateway, Common)
- [x] **Fase 2**: Servicios core (Solicitudes, Validacion, Feign)
- [x] **Fase 3**: Consumers (Auditoria, Notificaciones, Documentos)
- [x] **Fase 4**: Integraciones externas simuladas
- [x] **Fase 5**: Observabilidad (Zipkin, Micrometer Tracing)
- [x] **Fase 6**: Metricas (Prometheus, Grafana)
- [x] **Fase 6.5**: Logs centralizados (Loki, Promtail)
- [x] **Fase 7**: Resiliencia (DLQ, Retry, Parking Lot)

## Licencia

Este proyecto es un POC educativo.
