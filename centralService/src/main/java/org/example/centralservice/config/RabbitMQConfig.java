package org.example.centralservice.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    private static final Logger logger = LoggerFactory.getLogger(RabbitMQConfig.class);

    private static final String MEASUREMENTS_EXCHANGE = "measurements.exchange";
    private static final String MEASUREMENTS_QUEUE = "measurements.raw";
    private static final String ROUTING_KEY = "measurements.raw";

    @Bean
    public DirectExchange measurementsExchange() {
        logger.info("Declaring measurements exchange: {}", MEASUREMENTS_EXCHANGE);
        return new DirectExchange(MEASUREMENTS_EXCHANGE, true, false);
    }

    @Bean
    public Queue measurementsQueue() {
        logger.info("Declaring measurements queue: {}", MEASUREMENTS_QUEUE);
        return new Queue(MEASUREMENTS_QUEUE, true);
    }

    @Bean
    public Binding measurementsBinding() {
        logger.info("Binding queue {} to exchange {} with routing key {}", 
                MEASUREMENTS_QUEUE, MEASUREMENTS_EXCHANGE, ROUTING_KEY);
        return BindingBuilder
                .bind(measurementsQueue())
                .to(measurementsExchange())
                .with(ROUTING_KEY);
    }

    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}

