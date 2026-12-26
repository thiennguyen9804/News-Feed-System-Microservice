package com.example.fanout_service.messaging;

import java.time.OffsetDateTime;
import java.util.Objects;

public record FanoutPostToUserMessage(
        String postId,
        String recipientId,
        OffsetDateTime createdAt
) {
    public FanoutPostToUserMessage {
        requireIdentifier(postId, "postId");
        requireIdentifier(recipientId, "recipientId");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    private static void requireIdentifier(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
    }
}
