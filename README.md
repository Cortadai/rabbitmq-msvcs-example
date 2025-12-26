# POC Microservicios

[![Java](https://img.shields.io/badge/Java-17-orange.svg)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.1-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-2023.0.0-brightgreen.svg)](https://spring.io/projects/spring-cloud)
[![RabbitMQ](https://img.shields.io/badge/RabbitMQ-3.12-orange.svg)](https://www.rabbitmq.com/)

> Proof of Concept de arquitectura de microservicios con Spring Cloud, RabbitMQ y Event-Driven Architecture.

## Que es este proyecto?

Un sistema completo de gestion de solicitudes administrativas que demuestra:

- **Service Discovery** con Netflix Eureka
- **API Gateway** con Spring Cloud Gateway
- **Comunicacion sincrona** con OpenFeign
- **Comunicacion asincrona** con RabbitMQ (Topic Exchange)
- **Event-Driven Architecture** con multiples consumers
- **Integraciones externas** simuladas

## Arquitectura

```
┌─────────────────────────────────────────────────────────────────────────┐
│                              API Gateway                                 │
│                                :8080                                     │
└─────────────────────────────────┬───────────────────────────────────────┘
                                  │
        ┌─────────────────────────┼─────────────────────────┐
        │                         │                         │
        ▼                         ▼                         ▼
┌───────────────┐  Feign  ┌───────────────┐        ┌───────────────┐
│  solicitudes  │◄───────►│  validacion   │        │   auditoria   │
│    :8081      │         │    :8082      │        │    :8085      │
└───────┬───────┘         └───────────────┘        └───────▲───────┘
        │                                                   │
        │ Publish                                Subscribe (#)
        ▼                                                   │
┌───────────────────────────────────────────────────────────┴─────────────┐
│                         RabbitMQ (Topic Exchange)                        │
│                            solicitudes.exchange                          │
└─────┬─────────────────┬─────────────────┬─────────────────┬─────────────┘
      │                 │                 │                 │
      ▼                 ▼                 ▼                 ▼
┌───────────┐    ┌───────────┐    ┌───────────┐    ┌───────────┐
│  notific. │    │  documen. │    │  integra. │    │ auditoria │
│   :8084   │    │   :8086   │    │   :8087   │    │   :8085   │
└───────────┘    └─────┬─────┘    └─────┬─────┘    └───────────┘
                       │                │
                       └────────────────┘
                         Publish events
```

## Quick Start

```bash
# 1. Compilar
mvn clean package -DskipTests

# 2. Levantar con Docker
docker compose up --build -d

# 3. Esperar ~45 segundos y probar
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
| api-gateway | 8080 | API Gateway |
| solicitudes-service | 8081 | Orquestador principal |
| validacion-service | 8082 | Validacion de solicitudes |
| notificaciones-service | 8084 | Email/SMS simulado |
| auditoria-service | 8085 | Registro de eventos |
| documentos-service | 8086 | Generacion de PDFs |
| integraciones-service | 8087 | Integraciones externas |

## Flujo de Eventos

```
POST /api/solicitudes
    │
    ├──► SOLICITUD_CREADA ──► auditoria + notificaciones
    │
    ├──► Feign: validacion-service
    │
    ├──► SOLICITUD_VALIDADA ──► auditoria + notificaciones
    │
    └──► SOLICITUD_APROBADA ──► auditoria + notificaciones
              │                       + documentos + integraciones
              │
              ├──► DOCUMENTO_GENERADO ──► auditoria + notificaciones
              │
              └──► INTEGRACION_COMPLETADA ──► auditoria + notificaciones
```

## Observabilidad (3 Pilares)

| Pilar | Herramienta | URL |
|-------|-------------|-----|
| Traces | Zipkin | http://localhost:9411 |
| Metricas | Prometheus + Grafana | http://localhost:3000 (admin/admin) |
| Logs | Loki + Promtail | Integrado en Grafana |

## Resiliencia

- **Dead Letter Exchange (DLX)**: `solicitudes.dlx`
- **Dead Letter Queue (DLQ)**: `solicitudes.dlq`
- **Parking Lot**: `solicitudes.parking-lot`
- **Retry**: 3 intentos con backoff exponencial (1s, 2s, 4s)

## URLs Utiles

| Recurso | URL | Credenciales |
|---------|-----|--------------|
| Eureka Dashboard | http://localhost:8761 | - |
| RabbitMQ Management | http://localhost:15672 | guest/guest |
| API Gateway | http://localhost:8080 | - |
| Zipkin UI | http://localhost:9411 | - |
| Grafana | http://localhost:3000 | admin/admin |
| Prometheus | http://localhost:9090 | - |
| H2 Console | http://localhost:8085/h2-console | - |

## Documentacion

La documentacion completa se encuentra en la carpeta `docs/`:

- [README detallado](./docs/README.md)
- [Arquitectura](./docs/ARCHITECTURE.md) - Diagramas Mermaid
- [Sistema de Eventos](./docs/EVENTS.md) - RabbitMQ topology
- [Catalogo de Servicios](./docs/SERVICES.md)
- [Guia de Arranque](./docs/GETTING-STARTED.md)
- [Guia de Pruebas](./docs/TESTING-GUIDE.md)
- [Observabilidad](./docs/OBSERVABILITY.md) - Zipkin, Prometheus, Grafana, Loki
- [Resiliencia](./docs/RESILIENCE.md) - DLQ, Retry, Parking Lot

## Estado del Proyecto

- [x] Fase 1: Infraestructura (Eureka, Gateway, Common)
- [x] Fase 2: Servicios Core (Solicitudes, Validacion, Feign)
- [x] Fase 3: Consumers (Auditoria, Notificaciones, Documentos)
- [x] Fase 4: Integraciones Externas
- [x] Fase 5: Observabilidad (Zipkin - Distributed Tracing)
- [x] Fase 6: Metricas (Prometheus, Grafana)
- [x] Fase 6.5: Logs Centralizados (Loki, Promtail)
- [x] Fase 7: Resiliencia (DLQ, Retry, Parking Lot)

## Tecnologias

- Java 17
- Spring Boot 3.2.1
- Spring Cloud 2023.0.0
- Netflix Eureka
- Spring Cloud Gateway
- OpenFeign
- RabbitMQ 3.12
- Zipkin 3.x
- Prometheus 2.x
- Grafana 10.x
- Loki 3.x + Promtail
- H2 Database
- Docker & Docker Compose
