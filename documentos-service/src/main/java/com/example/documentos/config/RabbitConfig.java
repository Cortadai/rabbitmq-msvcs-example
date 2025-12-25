package com.example.documentos.config;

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
 * Configuracion de RabbitMQ para documentos-service.
 * Consume: solicitud.aprobada
 * Publica: documento.generado
 */
@Configuration
public class RabbitConfig {

    @Bean
    public TopicExchange solicitudesExchange() {
        return new TopicExchange(RabbitConstants.SOLICITUDES_EXCHANGE);
    }

    @Bean
    public Queue documentosQueue() {
        return QueueBuilder.durable(RabbitConstants.DOCUMENTOS_QUEUE).build();
    }

    /**
     * Solo escucha solicitud.aprobada para generar documentos
     */
    @Bean
    public Binding documentosBinding(Queue documentosQueue, TopicExchange solicitudesExchange) {
        return BindingBuilder
                .bind(documentosQueue)
                .to(solicitudesExchange)
                .with(RabbitConstants.RK_SOLICITUD_APROBADA);  // "solicitud.aprobada"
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
