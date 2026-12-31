# Data Model: Fanout Service Extraction

This feature moves processing, not ownership of domain data. Messages retain
the existing schema in `NewsFeedSystemDesign/contracts/openapi.yaml`.

## PostPublished

Represents a post event emitted by the monolith and consumed by Fanout Service.

| Field        | Type      | Required | Validation                                                  |
|--------------|-----------|----------|-------------------------------------------------------------|
| `event_id`   | string    | Yes      | Stable identifier for delivery tracing and replay handling. |
| `post_id`    | string    | Yes      | ID-only reference to the published post.                    |
| `author_id`  | string    | Yes      | ID-only reference to the author.                            |
| `created_at` | date-time | Yes      | Preserve the source timestamp and its instant.              |

The local monolith event continues to feed `NotificationListener`; the RabbitMQ
copy is consumed only by Fanout Service.

## FanoutPostToUser

Represents asynchronous delivery work for one recipient.

| Field          | Type      | Required | Validation                           |
|----------------|-----------|----------|--------------------------------------|
| `post_id`      | string    | Yes      | ID-only reference to the post.       |
| `recipient_id` | string    | Yes      | ID-only reference to the feed owner. |
| `created_at`   | date-time | Yes      | Preserve the source post time.       |

Use `(recipient_id, post_id)` as the stable work identity. Keep payload fields
unchanged; transport metadata may carry the same identity for deduplication.

## Fanout Decision

No new persistent domain entity is introduced. For each `PostPublished`:

1. Query whether the author meets the current celebrity threshold (`>= 10000`
   by default). If true, enqueue no push work.
2. Otherwise obtain follower IDs and filter them through current user settings.
   Preserve current behavior: muted and blocked authors and recipients marked
   `private` are excluded; do not add new visibility rules.
3. Publish one `FanoutPostToUser` work item per eligible recipient.

## TimelineEntry and CachedTimeline

Owned by the monolith Feed context. Each entry contains `post_id` and
`created_at`; the timeline is keyed by owner ID, sorted newest first, and capped
at the configured size (`1000` by default). The current store is process-local
memory. A repeated `(owner_id, post_id)` append must be a no-op so broker
redelivery does not duplicate an entry. Feed Service remains the owner and
performs the atomic update.
