package com.example.fanout_service.messaging;

import com.example.fanout_service.application.FanoutApplicationService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class PostPublishedRabbitListener {
    private static final Logger logger = LoggerFactory.getLogger(PostPublishedRabbitListener.class);

    private final FanoutApplicationService fanoutApplicationService;

    public PostPublishedRabbitListener(FanoutApplicationService fanoutApplicationService) {
        this.fanoutApplicationService = fanoutApplicationService;
    }

    @RabbitListener(queues = "${fanout.rabbitmq.post-published-queue}")
    public void onPostPublished(PostPublishedMessage event) {
        try {
            fanoutApplicationService.onPostPublished(event);
        } catch (RuntimeException exception) {
            logger.atError()
                    .addKeyValue("event_id", event.eventId())
                    .addKeyValue("post_id", event.postId())
                    .setCause(exception)
                    .log("PostPublished fanout processing failed");
            throw exception;
        }
    }
}
