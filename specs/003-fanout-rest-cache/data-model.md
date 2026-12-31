# Data Model: Fanout REST Ingress and Cache-Aside Reads

## CreatePostRequest

Post Service's public post-creation input. It contains required `content` and optional `media_urls`. The Load Balancer
routes this request to Post Service; Fanout does not accept it or create posts.

## CreatePostResponse

Post Service's public successful creation response with `post_id` and `created_at`. Post Service returns this after
persisting the post.

## PostPublished

The Post Service-to-Fanout handoff event. The existing contract fields are:

| Field        | Type      | Required | Meaning                                                          |
|--------------|-----------|----------|------------------------------------------------------------------|
| `event_id`   | string    | Yes      | Stable identity for a post-published event and retry correlation |
| `post_id`    | string    | Yes      | ID-only reference to the created post                            |
| `author_id`  | string    | Yes      | ID-only reference to the author                                  |
| `created_at` | date-time | Yes      | Post creation time used by delivery tasks                        |

Post Service sends this event only after post creation succeeds. Fanout accepts the same shape over REST or the existing
RabbitMQ input, and an event is sent over one input transport only.

## UserProfile

A read-only PostgreSQL identity record used by Fanout where a profile lookup is required.

| Field        | Type            | Meaning           |
|--------------|-----------------|-------------------|
| `id`         | string          | User ID           |
| `username`   | string          | Display name      |
| `avatar_url` | nullable string | Profile image URL |

## UserSettings

A read-only PostgreSQL recipient settings record.

| Field              | Type           | Meaning                                           |
|--------------------|----------------|---------------------------------------------------|
| `user_id`          | string         | Recipient ID and settings-row key                 |
| `muted_user_ids`   | set of strings | Authors muted by the recipient                    |
| `blocked_user_ids` | set of strings | Authors blocked by the recipient                  |
| `visibility`       | string         | Recipient visibility; `private` excludes delivery |

A missing settings row remains eligible, matching existing behavior.

## Cache Entry

Redis stores serialized read models in separate Fanout-owned namespaces:

- `fanout:identity:v1:user:{user_id}` for `UserProfile`.
- `fanout:identity:v1:settings:{user_id}` for `UserSettings` or an explicit no-row sentinel.

Cache entries are derived from PostgreSQL. The feature assumes user and settings source data does not change; eviction
can cause a normal cache miss and reload but no source invalidation is required.

## FanoutPostToUser

The existing delivery payload remains unchanged: `post_id`, `recipient_id`, and `created_at`. Fanout publishes one
message per eligible recipient. The external delivery worker owns delivery-queue consumption and feed writes.

## Eligibility Rules

A candidate recipient is excluded if the author is muted or blocked, or if recipient visibility is `private`
case-insensitively. A recipient with no settings row remains eligible. A failed cache miss read from PostgreSQL fails
processing instead of becoming an empty/default result.