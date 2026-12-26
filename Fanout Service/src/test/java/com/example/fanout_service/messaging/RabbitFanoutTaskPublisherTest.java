package com.example.fanout_service.messaging;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

class RabbitFanoutTaskPublisherTest {
    @Test
    void returnsOnlyAfterBrokerConfirmsTask() {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        doAnswer(invocation -> {
            CorrelationData correlationData = invocation.getArgument(3);
            correlationData.getFuture().complete(new CorrelationData.Confirm(true, null));
            return null;
        }).when(rabbitTemplate).convertAndSend(
                eq(""),
                eq("fanout.delivery"),
                any(FanoutPostToUserMessage.class),
                any(CorrelationData.class)
        );

        new RabbitFanoutTaskPublisher(rabbitTemplate, "fanout.delivery", Duration.ofSeconds(1))
                .publish(new FanoutPostToUserMessage(
                        "post-1",
                        "recipient-1",
                        java.time.OffsetDateTime.parse("2026-12-25T10:15:30Z")
                ));
    }

    @Test
    void failsWhenBrokerRejectsTask() {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        doAnswer(invocation -> {
            CorrelationData correlationData = invocation.getArgument(3);
            correlationData.getFuture().complete(new CorrelationData.Confirm(false, "rejected"));
            return null;
        }).when(rabbitTemplate).convertAndSend(
                eq(""),
                eq("fanout.delivery"),
                any(FanoutPostToUserMessage.class),
                any(CorrelationData.class)
        );

        assertThrows(
                AmqpException.class,
                () -> new RabbitFanoutTaskPublisher(rabbitTemplate, "fanout.delivery", Duration.ofSeconds(1))
                        .publish(new FanoutPostToUserMessage(
                                "post-1",
                                "recipient-1",
                                java.time.OffsetDateTime.parse("2026-12-25T10:15:30Z")
                        ))
        );
    }

    @Test
    void failsWhenBrokerDoesNotConfirmBeforeTimeout() {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);

        assertThrows(
                AmqpException.class,
                () -> new RabbitFanoutTaskPublisher(rabbitTemplate, "fanout.delivery", Duration.ofMillis(1))
                        .publish(new FanoutPostToUserMessage(
                                "post-1",
                                "recipient-1",
                                java.time.OffsetDateTime.parse("2026-12-25T10:15:30Z")
                        ))
        );
    }
}
