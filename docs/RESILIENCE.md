# Resiliencia: DLQ, Retry y Parking Lot

Este documento describe los mecanismos de resiliencia implementados para el manejo de mensajes fallidos en RabbitMQ.

## Arquitectura de Resiliencia

```mermaid
flowchart TB
    subgraph Producer
        PUB[Publisher]
    end

    subgraph Exchange
        TEX{solicitudes.exchange<br/>Topic}
        DLX{solicitudes.dlx<br/>Fanout}
    end

    subgraph Queues["Colas Principales"]
        AQ[auditoria.queue]
        NQ[notificaciones.queue]
        DQ[documentos.queue]
        IQ[integraciones.queue]
    end

    subgraph DLQ["Dead Letter Queue"]
        DLQQ[solicitudes.dlq]
    end

    subgraph ParkingLot["Parking Lot"]
        PLQ[solicitudes.parking-lot]
    end

    subgraph Listeners
        AL[AuditListener]
        DLL[DlqListener]
    end

    PUB --> TEX
    TEX --> AQ
    TEX --> NQ
    TEX --> DQ
    TEX --> IQ

    AQ -->|x-dead-letter-exchange| DLX
    NQ -->|x-dead-letter-exchange| DLX
    DQ -->|x-dead-letter-exchange| DLX
    IQ -->|x-dead-letter-exchange| DLX

    DLX --> DLQQ
    DLQQ --> DLL

    DLL -->|retry < MAX| TEX
    DLL -->|retry >= MAX| PLQ

    AQ --> AL
```

## Componentes

### 1. Dead Letter Exchange (DLX)

El DLX es un exchange de tipo **Fanout** que recibe todos los mensajes que no pudieron ser procesados por las colas principales.

```java
@Bean
public FanoutExchange deadLetterExchange() {
    return new FanoutExchange(RabbitConstants.DLX_EXCHANGE); // "solicitudes.dlx"
}
```

### 2. Colas con DLX Configurado

Todas las colas principales tienen configurado el argumento `x-dead-letter-exchange`:

```java
@Bean
public Queue auditoriaQueue() {
    return QueueBuilder.durable(RabbitConstants.AUDITORIA_QUEUE)
            .withArgument("x-dead-letter-exchange", RabbitConstants.DLX_EXCHANGE)
            .build();
}
```

### 3. Dead Letter Queue (DLQ)

Cola que recibe los mensajes fallidos desde el DLX:

```java
@Bean
public Queue deadLetterQueue() {
    return QueueBuilder.durable(RabbitConstants.DLQ_QUEUE).build(); // "solicitudes.dlq"
}
```

### 4. Parking Lot Queue

Destino final para mensajes que excedieron el maximo de reintentos:

```java
@Bean
public Queue parkingLotQueue() {
    return QueueBuilder.durable(RabbitConstants.PARKING_LOT_QUEUE).build(); // "solicitudes.parking-lot"
}
```

## Flujo de Reintentos

```mermaid
sequenceDiagram
    participant P as Producer
    participant Q as Queue
    participant L as Listener
    participant DLX as DLX
    participant DLQ as DLQ
    participant DLL as DlqListener
    participant PL as Parking Lot

    P->>Q: Mensaje
    Q->>L: Consume
    L->>L: Proceso falla (Exception)

    Note over L: Spring Retry: 3 intentos con backoff

    L-->>DLX: Mensaje rechazado (tras agotar retries)
    DLX->>DLQ: Forward

    DLQ->>DLL: Consume mensaje fallido

    alt retry_count < MAX_RETRY_ATTEMPTS
        DLL->>DLL: Incrementar x-retry-count
        DLL->>DLL: Sleep con backoff exponencial
        DLL->>Q: Reenviar a cola original
    else retry_count >= MAX_RETRY_ATTEMPTS
        DLL->>PL: Enviar a Parking Lot
    end
```

## Configuracion de Retry

### Constantes en `RabbitConstants.java`

```java
// Retry configuration
public static final int MAX_RETRY_ATTEMPTS = 3;
public static final long INITIAL_RETRY_DELAY = 1000L;  // 1 segundo
public static final double RETRY_MULTIPLIER = 2.0;
public static final long MAX_RETRY_DELAY = 10000L;     // 10 segundos
```

### RetryTemplate con Backoff Exponencial

```java
@Bean
public RetryTemplate retryTemplate() {
    RetryTemplate template = new RetryTemplate();

    // Politica de retry: max 3 intentos
    SimpleRetryPolicy retryPolicy = new SimpleRetryPolicy();
    retryPolicy.setMaxAttempts(RabbitConstants.MAX_RETRY_ATTEMPTS);
    template.setRetryPolicy(retryPolicy);

    // Backoff exponencial: 1s -> 2s -> 4s
    ExponentialBackOffPolicy backOffPolicy = new ExponentialBackOffPolicy();
    backOffPolicy.setInitialInterval(RabbitConstants.INITIAL_RETRY_DELAY);
    backOffPolicy.setMultiplier(RabbitConstants.RETRY_MULTIPLIER);
    backOffPolicy.setMaxInterval(RabbitConstants.MAX_RETRY_DELAY);
    template.setBackOffPolicy(backOffPolicy);

    return template;
}
```

### Listener Container Factory con Retry

```java
@Bean
public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
        ConnectionFactory connectionFactory,
        MessageConverter jsonMessageConverter,
        RetryTemplate retryTemplate,
        MessageRecoverer messageRecoverer) {

    SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
    factory.setConnectionFactory(connectionFactory);
    factory.setMessageConverter(jsonMessageConverter);
    factory.setObservationEnabled(true);

    // Configurar retry con backoff
    factory.setAdviceChain(
        RetryInterceptorBuilder
            .stateless()
            .retryOperations(retryTemplate)
            .recoverer(messageRecoverer)  // RejectAndDontRequeueRecoverer
            .build()
    );

    return factory;
}
```

## DlqListener

El `DlqListener` en `auditoria-service` procesa mensajes de la DLQ:

```java
@Component
public class DlqListener {

    @RabbitListener(queues = RabbitConstants.DLQ_QUEUE)
    public void processDlqMessage(Message failedMessage) {
        Map<String, Object> headers = failedMessage.getMessageProperties().getHeaders();

        int retryCount = getRetryCount(headers);
        String originalQueue = getOriginalQueue(headers);
        String originalExchange = getOriginalExchange(headers);
        String originalRoutingKey = getOriginalRoutingKey(headers);

        if (retryCount < RabbitConstants.MAX_RETRY_ATTEMPTS - 1) {
            // Reintentar: incrementar contador y reenviar
            retryCount++;
            failedMessage.getMessageProperties().setHeader("x-retry-count", retryCount);
            sleepWithBackoff(retryCount);
            rabbitTemplate.send(originalExchange, originalRoutingKey, failedMessage);
        } else {
            // Excedio reintentos: enviar a parking lot
            failedMessage.getMessageProperties().setHeader("x-parking-lot-reason",
                    "Exceeded max retries: " + RabbitConstants.MAX_RETRY_ATTEMPTS);
            rabbitTemplate.send("", RabbitConstants.PARKING_LOT_QUEUE, failedMessage);
        }
    }
}
```

## Headers Utilizados

### x-death (RabbitMQ)

Header automatico agregado por RabbitMQ cuando un mensaje es enviado al DLX:

```json
{
  "x-death": [
    {
      "queue": "auditoria.queue",
      "exchange": "solicitudes.exchange",
      "routing-keys": ["solicitud.creada"],
      "reason": "rejected",
      "count": 1
    }
  ]
}
```

### x-retry-count (Custom)

Header personalizado para rastrear numero de reintentos desde la DLQ:

```java
failedMessage.getMessageProperties().setHeader("x-retry-count", retryCount);
```

### Headers en Parking Lot

```java
failedMessage.getMessageProperties().setHeader("x-parking-lot-reason", "Exceeded max retries: 3");
failedMessage.getMessageProperties().setHeader("x-original-queue", originalQueue);
failedMessage.getMessageProperties().setHeader("x-original-exchange", originalExchange);
failedMessage.getMessageProperties().setHeader("x-original-routing-key", originalRoutingKey);
```

## Probar la Resiliencia

### 1. Simular Fallo

Crear una solicitud con "FAIL" en el nombre del solicitante:

```bash
curl -X POST http://localhost:8080/api/solicitudes \
  -H "Content-Type: application/json" \
  -d '{
    "solicitante": "Usuario FAIL Test",
    "email": "fail@example.com",
    "telefono": "+34666000001",
    "tipo": "PERMISO",
    "descripcion": "Solicitud para probar DLQ"
  }'
```

### 2. Verificar Colas

```bash
docker exec rabbitmq rabbitmqctl list_queues name messages
```

Salida esperada despues de reintentos:
```
name                        messages
solicitudes.dlq             0
solicitudes.parking-lot     6
auditoria.queue             0
```

### 3. Ver Logs del DlqListener

```bash
docker logs auditoria-service 2>&1 | grep "\[DLQ\]"
```

Salida esperada:
```
[DLQ] Mensaje fallido recibido. Intento: 1/3, Cola original: auditoria.queue
[DLQ] Reintentando mensaje (intento 1). Reenviando a exchange: solicitudes.exchange
[DLQ] Mensaje fallido recibido. Intento: 2/3, Cola original: auditoria.queue
[DLQ] Reintentando mensaje (intento 2). Reenviando a exchange: solicitudes.exchange
[DLQ] Mensaje fallido recibido. Intento: 3/3, Cola original: auditoria.queue
[DLQ] Mensaje excedio 3 reintentos. Enviando a PARKING LOT: solicitudes.parking-lot
```

## Monitoreo en RabbitMQ Management

Acceder a http://localhost:15672 (guest/guest):

1. **Queues**: Verificar mensajes en `solicitudes.dlq` y `solicitudes.parking-lot`
2. **Exchanges**: Ver `solicitudes.dlx` (Fanout)
3. **Bindings**: Verificar binding DLQ -> DLX

## Consideraciones

### Orden de Procesamiento

Los mensajes en la DLQ se procesan en orden FIFO, pero el backoff exponencial introduce delays que pueden alterar el orden relativo de mensajes de diferentes colas origen.

### Idempotencia

Es fundamental que los listeners sean **idempotentes** ya que un mensaje puede ser procesado multiples veces debido a reintentos.

### Alertas

Se recomienda configurar alertas cuando:
- `solicitudes.dlq` tiene mensajes por mas de X minutos
- `solicitudes.parking-lot` tiene nuevos mensajes

### Recuperacion Manual

Los mensajes en el Parking Lot requieren intervencion manual. Opciones:
1. Corregir el problema y republicar el mensaje
2. Descartar el mensaje si es obsoleto
3. Investigar la causa raiz del fallo

## Servicios Configurados

| Servicio | Cola | DLX Configurado |
|----------|------|-----------------|
| auditoria-service | auditoria.queue | Si |
| notificaciones-service | notificaciones.queue | Si |
| documentos-service | documentos.queue | Si |
| integraciones-service | integraciones.queue | Si |
