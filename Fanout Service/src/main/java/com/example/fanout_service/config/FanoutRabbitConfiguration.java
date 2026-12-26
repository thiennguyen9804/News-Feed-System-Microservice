package com.example.fanout_service.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;

@Configuration
public class FanoutRabbitConfiguration {
    @Bean
    Queue postPublishedQueue(
            @Value("${fanout.rabbitmq.post-published-queue}") String queue,
            @Value("${fanout.rabbitmq.post-published-dead-letter-queue}") String deadLetterQueue
    ) {
        return QueueBuilder.durable(queue)
                .deadLetterExchange("")
                .deadLetterRoutingKey(deadLetterQueue)
                .build();
    }

    @Bean
    Queue postPublishedDeadLetterQueue(
            @Value("${fanout.rabbitmq.post-published-dead-letter-queue}") String queue
    ) {
        return QueueBuilder.durable(queue).build();
    }

    @Bean
    Queue fanoutDeliveryQueue(
            @Value("${fanout.rabbitmq.delivery-queue}") String queue,
            @Value("${fanout.rabbitmq.delivery-dead-letter-queue}") String deadLetterQueue
    ) {
        return QueueBuilder.durable(queue)
                .deadLetterExchange("")
                .deadLetterRoutingKey(deadLetterQueue)
                .build();
    }

    @Bean
    Queue fanoutDeliveryDeadLetterQueue(
            @Value("${fanout.rabbitmq.delivery-dead-letter-queue}") String queue
    ) {
        return QueueBuilder.durable(queue).build();
    }

    @Bean
    MessageConverter rabbitMessageConverter() {
        JsonMapper mapper = JsonMapper.builder()
                .findAndAddModules()
                .disable(DateTimeFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
                .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                .build();
        return new JacksonJsonMessageConverter(mapper);
    }
}
