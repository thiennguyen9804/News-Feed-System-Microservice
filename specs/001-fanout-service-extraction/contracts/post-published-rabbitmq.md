# RabbitMQ Contract: PostPublished

## Purpose

Relay the existing monolith `PostPublished` domain event to Fanout Service.
This is an internal transport contract; it does not change the generated
OpenAPI schema or the local event used by Notification.

## Payload

```json
{
  "event_id": "event-123",
  "post_id": "post-456",
  "author_id": "user-789",
  "created_at": "2026-12-25T14:00:00Z"
}
```

Required fields and types match the `PostPublished` schema in
`NewsFeedSystemDesign/contracts/openapi.yaml`. `created_at` is an ISO-8601
date-time. Do not rename fields, add required fields, or change timestamp
semantics.

## Delivery

- The monolith relay uses Spring Modulith's JPA-backed persistent
  event-publication registry and waits for RabbitMQ publisher confirmation
  before marking the relay complete.
- The queue is durable and the consumer acknowledges only after eligible
  `FanoutPostToUser` work has been durably handed off.
- A redelivered event is safe to process; per-recipient timeline writes are
  idempotent by recipient and post.
- The notification listener continues to consume the original local event.
- RabbitMQ host, credentials, queue bindings, and secrets come from the existing
  runtime environment. No credentials are committed to this repository.
