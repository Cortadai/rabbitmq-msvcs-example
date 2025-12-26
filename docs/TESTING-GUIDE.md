# Guia de Pruebas

Esta guia describe como probar cada flujo del sistema y verificar su correcto funcionamiento.

## Prerequisitos

- Sistema levantado (ver [GETTING-STARTED.md](./GETTING-STARTED.md))
- Todos los servicios registrados en Eureka
- curl o similar disponible

---

## Flujo 1: Solicitud Aprobada (PERMISO)

### Descripcion
Solicitud valida de tipo PERMISO que se aprueba automaticamente.

### Request

```bash
curl -X POST http://localhost:8080/api/solicitudes \
  -H "Content-Type: application/json" \
  -d '{
    "solicitante": "Juan Garcia",
    "email": "juan@example.com",
    "telefono": "+34666111222",
    "tipo": "PERMISO",
    "descripcion": "Solicitud de permiso de obras menores en vivienda unifamiliar"
  }'
```

### Response esperado

```json
{
  "id": "uuid-generado",
  "solicitante": "Juan Garcia",
  "email": "juan@example.com",
  "telefono": "+34666111222",
  "tipo": "PERMISO",
  "descripcion": "Solicitud de permiso de obras menores en vivienda unifamiliar",
  "estado": "APROBADA",
  "createdAt": "2024-01-15T10:30:00Z"
}
```

### Verificaciones

**1. Auditoria (5 eventos)**
```bash
curl http://localhost:8080/api/auditoria
```

Eventos esperados (orden cronologico):
1. `SOLICITUD_CREADA`
2. `SOLICITUD_VALIDADA`
3. `SOLICITUD_APROBADA`
4. `DOCUMENTO_GENERADO`
5. `INTEGRACION_COMPLETADA`

**2. Logs de notificaciones**
```bash
docker compose logs notificaciones-service | grep -E "\[EMAIL\]|\[SMS\]"
```

Esperado:
- Email: "Solicitud recibida"
- Email: "Solicitud en proceso"
- Email + SMS: "Solicitud aprobada"
- Email: "Documento disponible"
- Email: "Integraciones completadas"

**3. Logs de documentos**
```bash
docker compose logs documentos-service | grep "\[PDF\]"
```

Esperado:
- `[PDF] GENERANDO DOCUMENTO`
- URL del documento generado

**4. Logs de integraciones**
```bash
docker compose logs integraciones-service | grep -E "\[ORCHESTRATOR\]|\[REGISTRO_CIVIL\]|\[HACIENDA\]"
```

Esperado:
- Registro Civil: OK
- Hacienda: OK
- Catastro: No aplica (PERMISO)

---

## Flujo 2: Solicitud Rechazada

### Descripcion
Solicitud con datos invalidos que es rechazada.

### Request (sin solicitante)

```bash
curl -X POST http://localhost:8080/api/solicitudes \
  -H "Content-Type: application/json" \
  -d '{
    "email": "invalido",
    "telefono": "123456",
    "tipo": "INVALIDO",
    "descripcion": "Corta"
  }'
```

### Response esperado

```json
{
  "id": "uuid-generado",
  "solicitante": null,
  "email": "invalido",
  "telefono": "123456",
  "tipo": "INVALIDO",
  "descripcion": "Corta",
  "estado": "RECHAZADA",
  "createdAt": "2024-01-15T10:30:00Z"
}
```

### Verificaciones

**1. Auditoria (2 eventos)**
```bash
curl http://localhost:8080/api/auditoria
```

Eventos esperados:
1. `SOLICITUD_CREADA`
2. `SOLICITUD_RECHAZADA` (con motivo en detalles)

**2. Logs de validacion**
```bash
docker compose logs validacion-service | grep "\[VALIDACION\]"
```

Esperado errores:
- Email no valido
- Telefono invalido
- Descripcion muy corta
- Tipo no valido
- Solicitante requerido

**3. Logs de notificaciones**
```bash
docker compose logs notificaciones-service | grep -E "\[EMAIL\]|\[SMS\]"
```

Esperado:
- Email: "Solicitud recibida"
- Email + SMS: "Solicitud rechazada"

**4. Verificar que NO hay eventos de documento/integraciones**
```bash
docker compose logs documentos-service | grep "RECHAZADA"
# No deberia haber output
```

---

## Flujo 3: Solicitud LICENCIA (Revision Manual)

### Descripcion
Solicitud tipo LICENCIA queda pendiente de revision manual.

### Request

```bash
curl -X POST http://localhost:8080/api/solicitudes \
  -H "Content-Type: application/json" \
  -d '{
    "solicitante": "Maria Lopez",
    "email": "maria@example.com",
    "telefono": "+34677888999",
    "tipo": "LICENCIA",
    "descripcion": "Solicitud de licencia de actividad para apertura de comercio"
  }'
```

### Response esperado

```json
{
  "id": "uuid-generado",
  "solicitante": "Maria Lopez",
  "email": "maria@example.com",
  "telefono": "+34677888999",
  "tipo": "LICENCIA",
  "descripcion": "Solicitud de licencia de actividad para apertura de comercio",
  "estado": "VALIDADA",
  "createdAt": "2024-01-15T10:30:00Z"
}
```

**Nota**: Estado es `VALIDADA`, no `APROBADA`.

### Verificaciones

**1. Auditoria (2 eventos)**
```bash
curl http://localhost:8080/api/auditoria
```

Eventos esperados:
1. `SOLICITUD_CREADA`
2. `SOLICITUD_VALIDADA`

**NO debe haber**:
- SOLICITUD_APROBADA
- DOCUMENTO_GENERADO
- INTEGRACION_COMPLETADA

**2. Verificar recomendacion REVISION_MANUAL**
```bash
docker compose logs validacion-service | grep "REVISION_MANUAL"
```

---

## Flujo 4: Verificar Integraciones con Catastro (LICENCIA aprobada manualmente)

Para probar Catastro, necesitariamos aprobar manualmente una LICENCIA. Como no tenemos ese endpoint, podemos simular enviando un evento directamente a RabbitMQ o modificar temporalmente el codigo.

---

## Consultas de Auditoria

### Listar todos los eventos

```bash
curl http://localhost:8080/api/auditoria
```

### Filtrar por solicitud (usando jq)

```bash
curl -s http://localhost:8080/api/auditoria | jq '.[] | select(.solicitudId | contains("primeros-8-chars"))'
```

### Contar eventos por tipo

```bash
curl -s http://localhost:8080/api/auditoria | jq 'group_by(.eventType) | map({type: .[0].eventType, count: length})'
```

### Ver en H2 Console

1. Abrir http://localhost:8085/h2-console
2. JDBC URL: `jdbc:h2:mem:auditoria`
3. Ejecutar:
```sql
SELECT event_type, COUNT(*)
FROM audit_entry
GROUP BY event_type;
```

---

## Verificacion de RabbitMQ

### Via Management UI

1. Abrir http://localhost:15672 (guest/guest)
2. Ir a **Queues**
3. Verificar que no hay mensajes pendientes (ready = 0)

### Via CLI

```bash
# Listar colas con mensajes
docker exec rabbitmq rabbitmqctl list_queues name messages

# Ver estadisticas de una cola
docker exec rabbitmq rabbitmqctl list_queues name messages consumers
```

---

## Pruebas de Carga (Opcional)

### Enviar multiples solicitudes

```bash
for i in {1..10}; do
  curl -s -X POST http://localhost:8080/api/solicitudes \
    -H "Content-Type: application/json" \
    -d "{
      \"solicitante\": \"Usuario $i\",
      \"email\": \"user$i@example.com\",
      \"telefono\": \"+3466600000$i\",
      \"tipo\": \"PERMISO\",
      \"descripcion\": \"Solicitud de prueba numero $i para verificar carga\"
    }" &
done
wait
echo "Completado"
```

### Verificar procesamiento

```bash
# Contar eventos en auditoria
curl -s http://localhost:8080/api/auditoria | jq 'length'

# Deberia ser 10 solicitudes * 5 eventos = 50 eventos
```

---

## Flujo 5: Pruebas de Observabilidad

### 5.1 Distributed Tracing (Zipkin)

**Prerequisito**: Enviar al menos una solicitud.

1. Abrir http://localhost:9411
2. Click en "Run Query"
3. Seleccionar un trace reciente

**Verificaciones**:

```bash
# Ver que Zipkin esta recibiendo traces
curl -s "http://localhost:9411/api/v2/services" | jq .
```

Esperado: Lista de servicios (api-gateway, solicitudes-service, validacion-service, etc.)

**En la UI de Zipkin**:
- Verificar span del API Gateway
- Verificar span de llamada Feign (solicitudes → validacion)
- Verificar spans de RabbitMQ (publish/consume)
- Verificar correlacion de traceId en todos los servicios

### 5.2 Metricas (Prometheus)

1. Abrir http://localhost:9090
2. Ir a Status > Targets
3. Verificar que todos los endpoints estan UP

**Queries de prueba**:

```promql
# Solicitudes HTTP totales
http_server_requests_seconds_count

# Memoria JVM por servicio
jvm_memory_used_bytes{area="heap"}

# Mensajes RabbitMQ consumidos
spring_rabbitmq_listener_seconds_count

# Solicitudes por servicio
http_server_requests_seconds_count{uri="/api/solicitudes"}
```

**Verificar endpoints de metricas**:

```bash
# Metricas del gateway
curl -s http://localhost:8080/actuator/prometheus | head -20

# Metricas de solicitudes
curl -s http://localhost:8081/actuator/prometheus | head -20
```

### 5.3 Dashboards (Grafana)

1. Abrir http://localhost:3000 (admin/admin)
2. Ir a Dashboards > Browse
3. Abrir "Microservices Dashboard"

**Verificaciones**:
- [ ] Paneles de Request Rate muestran datos
- [ ] Paneles de Memory Usage muestran datos
- [ ] Paneles de HTTP Status Codes muestran datos

### 5.4 Logs Centralizados (Loki)

1. En Grafana, ir a Explore
2. Seleccionar datasource "Loki"
3. Ejecutar query:

```logql
{container_name=~".*service.*"}
```

**Queries utiles**:

```logql
# Logs de solicitudes-service
{container_name=~".*solicitudes.*"}

# Logs con errores
{container_name=~".*service.*"} |= "ERROR"

# Logs de un traceId especifico
{container_name=~".*service.*"} |= "traceId=abc123"

# Logs de auditoria
{container_name=~".*auditoria.*"} |= "[AUDIT]"
```

**Verificar correlacion Logs → Traces**:
1. En Grafana Explore, buscar un log con traceId
2. Click en el traceId para ir a Zipkin
3. Verificar que el trace corresponde al log

---

## Flujo 6: Pruebas de Resiliencia (DLQ + Retry)

### 6.1 Simular Fallo y Verificar Reintentos

**Nota**: Para probar fallos, el sistema detecta si el solicitante contiene "FAIL".

```bash
# Enviar solicitud que fallara en auditoria
curl -X POST http://localhost:8080/api/solicitudes \
  -H "Content-Type: application/json" \
  -d '{
    "solicitante": "Usuario FAIL Test",
    "email": "fail@example.com",
    "telefono": "+34666999888",
    "tipo": "PERMISO",
    "descripcion": "Solicitud para probar el sistema de reintentos y DLQ"
  }'
```

**Verificar reintentos en logs**:

```bash
docker compose logs auditoria-service | grep -E "Attempt|retry|FAIL"
```

Esperado:
- 3 intentos con backoff exponencial (1s, 2s, 4s)
- Mensaje movido a DLQ despues del 3er intento

### 6.2 Verificar Dead Letter Queue

```bash
# Ver mensajes en DLQ
docker exec rabbitmq rabbitmqctl list_queues name messages | grep dlq

# Esperado: solicitudes.dlq con 1 mensaje
```

**En RabbitMQ Management** (http://localhost:15672):
1. Ir a Queues
2. Click en `solicitudes.dlq`
3. Get Messages > Get Message(s)
4. Verificar headers `x-death` con informacion del fallo

### 6.3 Verificar Parking Lot

El DlqListener procesa mensajes de la DLQ. Si fallan nuevamente, van al Parking Lot.

```bash
# Ver mensajes en parking lot
docker exec rabbitmq rabbitmqctl list_queues name messages | grep parking

# Verificar logs del DLQ listener
docker compose logs auditoria-service | grep -E "\[DLQ\]|\[PARKING-LOT\]"
```

### 6.4 Verificar Configuracion de Retry

```bash
# Verificar que las colas tienen DLX configurado
docker exec rabbitmq rabbitmqctl list_queues name arguments | grep -A2 "auditoria"
```

Esperado: `x-dead-letter-exchange` apuntando a `solicitudes.dlx`

### 6.5 Limpiar DLQ y Parking Lot

```bash
# Purgar DLQ
docker exec rabbitmq rabbitmqctl purge_queue solicitudes.dlq

# Purgar Parking Lot
docker exec rabbitmq rabbitmqctl purge_queue solicitudes.parking-lot
```

---

## Resumen de Endpoints de Prueba

| Endpoint | Metodo | Descripcion |
|----------|--------|-------------|
| `http://localhost:8761` | GET | Eureka Dashboard |
| `http://localhost:15672` | GET | RabbitMQ Management |
| `http://localhost:8080/api/solicitudes` | POST | Crear solicitud |
| `http://localhost:8080/api/auditoria` | GET | Ver eventos |
| `http://localhost:8085/h2-console` | GET | H2 Console |
| `http://localhost:8087/api/integraciones/status` | GET | Estado integraciones |
| `http://localhost:9411` | GET | Zipkin UI |
| `http://localhost:9090` | GET | Prometheus |
| `http://localhost:3000` | GET | Grafana (admin/admin) |
| `http://localhost:3100/ready` | GET | Loki health check |

---

## Checklist de Pruebas

### Infraestructura
- [ ] Eureka muestra todos los servicios (7 servicios)
- [ ] RabbitMQ tiene exchanges y colas creadas
- [ ] H2 Console accesible con datos

### Flujos de Negocio
- [ ] Solicitud PERMISO -> APROBADA con 5 eventos
- [ ] Solicitud invalida -> RECHAZADA con 2 eventos
- [ ] Solicitud LICENCIA -> VALIDADA con 2 eventos
- [ ] Notificaciones genera logs de email/SMS
- [ ] Documentos genera URL de PDF
- [ ] Integraciones llama a Registro Civil y Hacienda
- [ ] Auditoria persiste todos los eventos

### Observabilidad (Fase 5-6.5)
- [ ] Zipkin muestra traces distribuidos
- [ ] Zipkin correlaciona spans de Feign y RabbitMQ
- [ ] Prometheus scrape targets todos UP
- [ ] Grafana dashboards muestran metricas
- [ ] Loki recibe logs de todos los contenedores
- [ ] Correlacion logs -> traces funciona

### Resiliencia (Fase 7)
- [ ] Solicitud con "FAIL" genera reintentos (3 intentos)
- [ ] Mensaje llega a DLQ despues de reintentos
- [ ] DLQ Listener procesa mensajes fallidos
- [ ] Parking Lot recibe mensajes irrecuperables
- [ ] Backoff exponencial visible en logs (1s, 2s, 4s)
