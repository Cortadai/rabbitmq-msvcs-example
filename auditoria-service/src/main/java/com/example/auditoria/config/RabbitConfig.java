package com.example.auditoria.config;

import com.example.common.config.RabbitConstants;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.amqp.rabbit.retry.RejectAndDontRequeueRecoverer;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.backoff.ExponentialBackOffPolicy;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.support.RetryTemplate;

/**
 * Configuracion de RabbitMQ para auditoria-service.
 * Binding: # (recibe TODOS los eventos)
 * Incluye retry con backoff exponencial y DLQ.
 */
@Configuration
public class RabbitConfig {

    @Bean
    public TopicExchange solicitudesExchange() {
        return new TopicExchange(RabbitConstants.SOLICITUDES_EXCHANGE);
    }

    /**
     * Dead Letter Exchange (DLX) - Fanout para recibir todos los mensajes fallidos.
     */
    @Bean
    public FanoutExchange deadLetterExchange() {
        return new FanoutExchange(RabbitConstants.DLX_EXCHANGE);
    }

    /**
     * Dead Letter Queue (DLQ) - Recibe mensajes que fallaron en las colas principales.
     */
    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(RabbitConstants.DLQ_QUEUE).build();
    }

    /**
     * Parking Lot Queue - Destino final para mensajes que excedieron reintentos.
     */
    @Bean
    public Queue parkingLotQueue() {
        return QueueBuilder.durable(RabbitConstants.PARKING_LOT_QUEUE).build();
    }

    /**
     * Binding DLQ al DLX.
     */
    @Bean
    public Binding dlqBinding(Queue deadLetterQueue, FanoutExchange deadLetterExchange) {
        return BindingBuilder.bind(deadLetterQueue).to(deadLetterExchange);
    }

    @Bean
    public Queue auditoriaQueue() {
        return QueueBuilder.durable(RabbitConstants.AUDITORIA_QUEUE)
                .withArgument("x-dead-letter-exchange", RabbitConstants.DLX_EXCHANGE)
                .build();
    }

    /**
     * Binding con patron # para recibir absolutamente TODO.
     */
    @Bean
    public Binding auditoriaBinding(Queue auditoriaQueue, TopicExchange solicitudesExchange) {
        return BindingBuilder
                .bind(auditoriaQueue)
                .to(solicitudesExchange)
                .with(RabbitConstants.PATTERN_ALL);  // "#"
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return new Jackson2JsonMessageConverter(mapper);
    }

    /**
     * RetryTemplate con backoff exponencial.
     */
    @Bean
    public RetryTemplate retryTemplate() {
        RetryTemplate template = new RetryTemplate();

        // Politica de retry: max 3 intentos
        SimpleRetryPolicy retryPolicy = new SimpleRetryPolicy();
        retryPolicy.setMaxAttempts(RabbitConstants.MAX_RETRY_ATTEMPTS);
        template.setRetryPolicy(retryPolicy);

        // Backoff exponencial: 1s, 2s, 4s...
        ExponentialBackOffPolicy backOffPolicy = new ExponentialBackOffPolicy();
        backOffPolicy.setInitialInterval(RabbitConstants.INITIAL_RETRY_DELAY);
        backOffPolicy.setMultiplier(RabbitConstants.RETRY_MULTIPLIER);
        backOffPolicy.setMaxInterval(RabbitConstants.MAX_RETRY_DELAY);
        template.setBackOffPolicy(backOffPolicy);

        return template;
    }

    /**
     * Recoverer que rechaza el mensaje sin requeue (va a DLQ).
     */
    @Bean
    public MessageRecoverer messageRecoverer() {
        return new RejectAndDontRequeueRecoverer();
    }

    /**
     * RabbitTemplate configurado con JSON converter y observabilidad.
     */
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
                                         MessageConverter jsonMessageConverter,
                                         ObservationRegistry observationRegistry) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter);
        template.setObservationEnabled(true);
        return template;
    }

    /**
     * Listener Container Factory con observabilidad, retry y DLQ support.
     */
    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory,
            MessageConverter jsonMessageConverter,
            ObservationRegistry observationRegistry,
            RetryTemplate retryTemplate,
            MessageRecoverer messageRecoverer) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jsonMessageConverter);
        factory.setObservationEnabled(true);
        // Configurar retry con backoff
        factory.setAdviceChain(
            org.springframework.amqp.rabbit.config.RetryInterceptorBuilder
                .stateless()
                .retryOperations(retryTemplate)
                .recoverer(messageRecoverer)
                .build()
        );
        return factory;
    }

    /**
     * RabbitAdmin para declarar automaticamente exchanges, queues y bindings al inicio.
     */
    @Bean
    public RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        RabbitAdmin admin = new RabbitAdmin(connectionFactory);
        admin.setAutoStartup(true);
        return admin;
    }
}
