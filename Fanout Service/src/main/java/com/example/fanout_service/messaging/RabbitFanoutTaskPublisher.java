package com.example.fanout_service.messaging;

import com.example.fanout_service.application.FanoutTaskPublisher;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class RabbitFanoutTaskPublisher implements FanoutTaskPublisher {
    private final RabbitTemplate rabbitTemplate;
    private final String deliveryQueue;
    private final Duration confirmTimeout;

    public RabbitFanoutTaskPublisher(
            RabbitTemplate rabbitTemplate,
            @Value("${fanout.rabbitmq.delivery-queue}") String deliveryQueue,
            @Value("${fanout.rabbitmq.confirm-timeout}") Duration confirmTimeout
    ) {
        this.rabbitTemplate = rabbitTemplate;
        this.deliveryQueue = deliveryQueue;
        this.confirmTimeout = confirmTimeout;
    }

    @Override
    public void publish(FanoutPostToUserMessage message) {
        CorrelationData correlationData = new CorrelationData(UUID.randomUUID().toString());
        rabbitTemplate.convertAndSend("", deliveryQueue, message, correlationData);

        try {
            CorrelationData.Confirm confirm = correlationData.getFuture()
                    .get(confirmTimeout.toMillis(), TimeUnit.MILLISECONDS);
            if (!confirm.ack()) {
                throw new AmqpException("RabbitMQ rejected fanout delivery task");
            }
            if (correlationData.getReturned() != null) {
                throw new AmqpException("RabbitMQ returned fanout delivery task as unroutable");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AmqpException("Interrupted while waiting for RabbitMQ publisher confirm", exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw new AmqpException("RabbitMQ publisher confirm failed", exception);
        }
    }
}
