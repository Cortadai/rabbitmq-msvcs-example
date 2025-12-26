package com.example.notificaciones.config;

import com.example.common.config.RabbitConstants;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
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
 * Configuracion de RabbitMQ para notificaciones-service.
 * Bindings: solicitud.*, documento.generado, integracion.completada
 * Incluye retry con backoff exponencial y DLQ.
 */
@Configuration
public class RabbitConfig {

    @Bean
    public TopicExchange solicitudesExchange() {
        return new TopicExchange(RabbitConstants.SOLICITUDES_EXCHANGE);
    }

    @Bean
    public Queue notificacionesQueue() {
        return QueueBuilder.durable(RabbitConstants.NOTIFICACIONES_QUEUE)
                .withArgument("x-dead-letter-exchange", RabbitConstants.DLX_EXCHANGE)
                .build();
    }

    /**
     * Binding para todos los eventos de solicitud (solicitud.*)
     */
    @Bean
    public Binding notificacionesSolicitudBinding(Queue notificacionesQueue, TopicExchange solicitudesExchange) {
        return BindingBuilder
                .bind(notificacionesQueue)
                .to(solicitudesExchange)
                .with(RabbitConstants.PATTERN_SOLICITUD_ALL);  // "solicitud.*"
    }

    /**
     * Binding para documento.generado
     */
    @Bean
    public Binding notificacionesDocumentoBinding(Queue notificacionesQueue, TopicExchange solicitudesExchange) {
        return BindingBuilder
                .bind(notificacionesQueue)
                .to(solicitudesExchange)
                .with(RabbitConstants.RK_DOCUMENTO_GENERADO);  // "documento.generado"
    }

    /**
     * Binding para integracion.completada
     */
    @Bean
    public Binding notificacionesIntegracionBinding(Queue notificacionesQueue, TopicExchange solicitudesExchange) {
        return BindingBuilder
                .bind(notificacionesQueue)
                .to(solicitudesExchange)
                .with(RabbitConstants.RK_INTEGRACION_COMPLETADA);  // "integracion.completada"
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return new Jackson2JsonMessageConverter(mapper);
    }

    @Bean
    public RetryTemplate retryTemplate() {
        RetryTemplate template = new RetryTemplate();
        SimpleRetryPolicy retryPolicy = new SimpleRetryPolicy();
        retryPolicy.setMaxAttempts(RabbitConstants.MAX_RETRY_ATTEMPTS);
        template.setRetryPolicy(retryPolicy);

        ExponentialBackOffPolicy backOffPolicy = new ExponentialBackOffPolicy();
        backOffPolicy.setInitialInterval(RabbitConstants.INITIAL_RETRY_DELAY);
        backOffPolicy.setMultiplier(RabbitConstants.RETRY_MULTIPLIER);
        backOffPolicy.setMaxInterval(RabbitConstants.MAX_RETRY_DELAY);
        template.setBackOffPolicy(backOffPolicy);
        return template;
    }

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
        factory.setAdviceChain(
            org.springframework.amqp.rabbit.config.RetryInterceptorBuilder
                .stateless()
                .retryOperations(retryTemplate)
                .recoverer(messageRecoverer)
                .build()
        );
        return factory;
    }
}
