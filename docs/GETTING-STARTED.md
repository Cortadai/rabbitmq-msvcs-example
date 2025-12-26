# Guia de Arranque

## Prerequisitos

### Software requerido

| Software | Version minima | Verificar instalacion |
|----------|---------------|----------------------|
| Java JDK | 17+ | `java -version` |
| Maven | 3.8+ | `mvn -version` |
| Docker | 20+ | `docker --version` |
| Docker Compose | 2.0+ | `docker compose version` |

### Puertos necesarios

Asegurate de que estos puertos estan libres:

| Puerto | Servicio |
|--------|----------|
| 5672 | RabbitMQ (AMQP) |
| 15672 | RabbitMQ Management |
| 8761 | Eureka Server |
| 8080 | API Gateway |
| 8081 | solicitudes-service |
| 8082 | validacion-service |
| 8084 | notificaciones-service |
| 8085 | auditoria-service |
| 8086 | documentos-service |
| 8087 | integraciones-service |
| 9411 | Zipkin (Tracing) |
| 9090 | Prometheus (Metricas) |
| 3000 | Grafana (Dashboards) |
| 3100 | Loki (Logs) |

---

## Opcion 1: Docker Compose (Recomendado)

### Paso 1: Compilar el proyecto

```bash
cd poc-microservicios
mvn clean package -DskipTests
```

Esto genera los JARs en `*/target/*.jar` para cada servicio.

### Paso 2: Levantar todos los servicios

```bash
docker compose up --build -d
```

Esto:
1. Construye las imagenes Docker
2. Crea la red `microservices`
3. Inicia RabbitMQ y Eureka primero
4. Espera health checks
5. Inicia el resto de servicios

### Paso 3: Verificar el arranque

```bash
# Ver logs en tiempo real
docker compose logs -f

# Ver estado de contenedores
docker compose ps
```

### Paso 4: Esperar registro en Eureka

Los servicios tardan ~30-45 segundos en registrarse. Verifica:

```bash
# Listar servicios registrados
curl -s http://localhost:8761/eureka/apps | grep -oE "<app>.*?</app>"
```

Deberias ver:
```
<app>API-GATEWAY</app>
<app>AUDITORIA-SERVICE</app>
<app>DOCUMENTOS-SERVICE</app>
<app>INTEGRACIONES-SERVICE</app>
<app>NOTIFICACIONES-SERVICE</app>
<app>SOLICITUDES-SERVICE</app>
<app>VALIDACION-SERVICE</app>
```

### Paso 5: Probar el sistema

```bash
curl -X POST http://localhost:8080/api/solicitudes \
  -H "Content-Type: application/json" \
  -d '{
    "solicitante": "Test User",
    "email": "test@example.com",
    "telefono": "+34666111222",
    "tipo": "PERMISO",
    "descripcion": "Solicitud de prueba de arranque del sistema"
  }'
```

### Comandos utiles

```bash
# Parar todos los servicios
docker compose down

# Parar y eliminar volumenes
docker compose down -v

# Reiniciar un servicio especifico
docker compose restart solicitudes-service

# Ver logs de un servicio
docker compose logs -f solicitudes-service

# Reconstruir un servicio
docker compose up --build -d solicitudes-service
```

---

## Opcion 2: Ejecucion Local (Desarrollo)

### Paso 1: Iniciar RabbitMQ

```bash
docker run -d --name rabbitmq \
  -p 5672:5672 -p 15672:15672 \
  rabbitmq:3.12-management-alpine
```

### Paso 2: Compilar todo

```bash
mvn clean compile
```

### Paso 3: Iniciar servicios en orden

Abre terminales separadas para cada servicio:

**Terminal 1: Eureka Server**
```bash
cd eureka-server
mvn spring-boot:run
```

**Terminal 2: API Gateway** (esperar a que Eureka este UP)
```bash
cd api-gateway
mvn spring-boot:run
```

**Terminal 3: Validacion Service**
```bash
cd validacion-service
mvn spring-boot:run
```

**Terminal 4: Solicitudes Service**
```bash
cd solicitudes-service
mvn spring-boot:run
```

**Terminal 5: Auditoria Service**
```bash
cd auditoria-service
mvn spring-boot:run
```

**Terminal 6: Notificaciones Service**
```bash
cd notificaciones-service
mvn spring-boot:run
```

**Terminal 7: Documentos Service**
```bash
cd documentos-service
mvn spring-boot:run
```

**Terminal 8: Integraciones Service**
```bash
cd integraciones-service
mvn spring-boot:run
```

---

## Verificacion del Sistema

### 1. Eureka Dashboard

Abre http://localhost:8761 en tu navegador.

Deberias ver todos los servicios registrados en la seccion "Instances currently registered with Eureka".

### 2. RabbitMQ Management

Abre http://localhost:15672 (usuario: guest, password: guest).

Verifica:
- **Exchanges**: `solicitudes.exchange` debe existir
- **Queues**: Deben existir las 4 colas (auditoria, notificaciones, documentos, integraciones)
- **Bindings**: Cada cola debe tener sus bindings configurados

### 3. Health Checks

```bash
# Gateway
curl http://localhost:8080/actuator/health

# Solicitudes
curl http://localhost:8081/actuator/health

# Validacion
curl http://localhost:8082/actuator/health

# Auditoria
curl http://localhost:8085/actuator/health
```

### 4. H2 Console (Auditoria)

Abre http://localhost:8085/h2-console

- JDBC URL: `jdbc:h2:mem:auditoria`
- User: `sa`
- Password: (vacio)

```sql
SELECT * FROM AUDIT_ENTRY ORDER BY RECEIVED_AT DESC;
```

### 5. Observabilidad (3 Pilares)

**Zipkin (Distributed Tracing)**

Abre http://localhost:9411

1. Click en "Run Query" para ver traces recientes
2. Selecciona un trace para ver el flujo completo
3. Verifica spans de: Gateway → Solicitudes → Validacion → RabbitMQ → Consumers

**Prometheus (Metricas)**

Abre http://localhost:9090

```promql
# Verificar targets activos
Status > Targets

# Metricas de ejemplo
http_server_requests_seconds_count
jvm_memory_used_bytes
rabbitmq_consumed_total
```

**Grafana (Dashboards)**

Abre http://localhost:3000 (usuario: admin, password: admin)

1. Ir a Dashboards > Browse
2. Abrir "Microservices Dashboard" para metricas
3. Abrir "Logs Dashboard" para logs centralizados
4. Explorar logs por servicio con query: `{container_name=~".*solicitudes.*"}`

**Loki (Logs)**

Verificar que Loki esta funcionando:
```bash
curl http://localhost:3100/ready
# Esperado: ready
```

### 6. Resiliencia (DLQ)

**RabbitMQ - Dead Letter Queues**

Abre http://localhost:15672 (guest/guest) > Queues

Verifica que existen:
- `solicitudes.dlq` - Dead Letter Queue
- `solicitudes.parking-lot` - Mensajes irrecuperables

```bash
# Ver mensajes en DLQ
docker exec rabbitmq rabbitmqctl list_queues name messages | grep -E "dlq|parking"
```

---

## Troubleshooting

### Problema: Servicio no se registra en Eureka

**Sintoma**: El servicio no aparece en el dashboard de Eureka.

**Solucion**:
1. Verifica que Eureka Server esta corriendo
2. Revisa la configuracion `eureka.client.service-url.defaultZone`
3. Espera 30 segundos (tiempo de registro)

```bash
# Verificar conectividad
curl http://localhost:8761/actuator/health
```

### Problema: Feign no encuentra el servicio

**Sintoma**: Error `Load balancer does not contain an instance for the service`

**Solucion**:
1. Verifica que el servicio destino esta registrado en Eureka
2. Espera a que se propague el registro (~30s)
3. Revisa el nombre del servicio en `@FeignClient`

### Problema: Mensajes no llegan a los consumers

**Sintoma**: Los eventos no se procesan.

**Solucion**:
1. Verifica que RabbitMQ esta corriendo
2. Revisa los bindings en RabbitMQ Management
3. Comprueba los logs del consumer

```bash
docker compose logs notificaciones-service | grep -i error
```

### Problema: Puerto en uso

**Sintoma**: `Address already in use`

**Solucion**:
```bash
# Encontrar proceso en el puerto (Windows)
netstat -ano | findstr :8080

# Encontrar proceso en el puerto (Linux/Mac)
lsof -i :8080

# Matar proceso
taskkill /PID <pid> /F  # Windows
kill -9 <pid>           # Linux/Mac
```

### Problema: Contenedor no arranca

**Sintoma**: Container exits immediately

**Solucion**:
```bash
# Ver logs del contenedor
docker compose logs <servicio>

# Verificar que el JAR existe
ls -la <servicio>/target/*.jar
```

---

## Limpieza

### Limpiar Docker

```bash
# Parar y eliminar contenedores
docker compose down -v

# Eliminar imagenes del proyecto
docker rmi $(docker images 'poc-microservicios*' -q)

# Limpieza general de Docker
docker system prune -f
```

### Limpiar Maven

```bash
mvn clean
```
