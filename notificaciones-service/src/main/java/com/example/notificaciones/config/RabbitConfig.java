package com.example.notificaciones.config;

import com.example.common.config.RabbitConstants;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuracion de RabbitMQ para notificaciones-service.
 * Bindings: solicitud.*, documento.generado, integracion.completada
 */
@Configuration
public class RabbitConfig {

    @Bean
    public TopicExchange solicitudesExchange() {
        return new TopicExchange(RabbitConstants.SOLICITUDES_EXCHANGE);
    }

    @Bean
    public Queue notificacionesQueue() {
        return QueueBuilder.durable(RabbitConstants.NOTIFICACIONES_QUEUE).build();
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
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
                                         MessageConverter jsonMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter);
        return template;
    }
}
