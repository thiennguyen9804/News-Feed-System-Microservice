# RabbitMQ Contract: FanoutPostToUser

## Purpose

Carry one eligible post-to-recipient timeline delivery from Fanout Service to
its worker.

## Payload

```json
{
  "post_id": "post-456",
  "recipient_id": "user-789",
  "created_at": "2026-12-25T14:00:00Z"
}
```

Required fields and types match the `FanoutPostToUser` schema in
`NewsFeedSystemDesign/contracts/openapi.yaml`. Keep the payload unchanged.

## Delivery and Retry

- Publish one message for each recipient returned by the existing eligibility
  rule.
- Use `(recipient_id, post_id)` as the deterministic message identity.
- A worker acknowledges only after the existing Feed write boundary succeeds.
- Retry transient failures. Repeated writes must not create duplicate timeline
  entries.
- Preserve the existing newest-first ordering and timeline size cap.
