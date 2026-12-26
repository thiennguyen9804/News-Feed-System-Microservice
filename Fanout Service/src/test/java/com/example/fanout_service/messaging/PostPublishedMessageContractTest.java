package com.example.fanout_service.messaging;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PostPublishedMessageContractTest {
    private final JsonMapper mapper = JsonMapper.builder()
            .findAndAddModules()
            .disable(DateTimeFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .build();

    @Test
    void readsExistingSnakeCaseEventAndPreservesTimestamp() throws Exception {
        PostPublishedMessage message = mapper.readValue("""
                {
                  "event_id":"evt-1",
                  "post_id":"post-1",
                  "author_id":"author-1",
                  "created_at":"2026-12-25T10:15:30+07:00"
                }
                """, PostPublishedMessage.class);

        assertEquals("evt-1", message.eventId());
        assertEquals("post-1", message.postId());
        assertEquals("author-1", message.authorId());
        assertEquals(OffsetDateTime.parse("2026-12-25T10:15:30+07:00"), message.createdAt());
    }

    @Test
    void writesFanoutTaskUsingExistingSnakeCaseFields() throws Exception {
        FanoutPostToUserMessage message = new FanoutPostToUserMessage(
                "post-1",
                "recipient-1",
                OffsetDateTime.parse("2026-12-25T10:15:30Z")
        );

        assertEquals(
                "{\"post_id\":\"post-1\",\"recipient_id\":\"recipient-1\",\"created_at\":\"2026-12-25T10:15:30Z\"}",
                mapper.writeValueAsString(message)
        );
    }
}
