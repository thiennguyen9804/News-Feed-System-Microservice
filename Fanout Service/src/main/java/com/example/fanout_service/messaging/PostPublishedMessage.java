package com.example.fanout_service.messaging;

import java.time.OffsetDateTime;
import java.util.Objects;

public record PostPublishedMessage(
        String eventId,
        String postId,
        String authorId,
        OffsetDateTime createdAt
) {
    public PostPublishedMessage {
        requireIdentifier(eventId, "eventId");
        requireIdentifier(postId, "postId");
        requireIdentifier(authorId, "authorId");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    private static void requireIdentifier(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
    }
}
