package com.example.solicitudes.config;

import com.example.common.config.RabbitConstants;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuracion de RabbitMQ para el producer.
 * Declara exchanges principales, DLX, DLQ y Parking Lot.
 */
@Configuration
public class RabbitConfig {

    /**
     * Topic Exchange para eventos de solicitudes.
     */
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

    /**
     * Converter JSON para mensajes.
     */
    @Bean
    public MessageConverter jsonMessageConverter() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return new Jackson2JsonMessageConverter(mapper);
    }

    /**
     * RabbitTemplate configurado con JSON converter y observabilidad.
     * La observacion permite propagar trace IDs a traves de mensajes.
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
     * RabbitAdmin para declarar automaticamente exchanges, queues y bindings al inicio.
     */
    @Bean
    public RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        RabbitAdmin admin = new RabbitAdmin(connectionFactory);
        admin.setAutoStartup(true);
        return admin;
    }
}
