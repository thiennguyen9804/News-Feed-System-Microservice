# Data Model: Direct Fanout Data Access

This feature changes only where Fanout Service reads relationships and user
settings. It does not create or write domain data.

## User and Follows Relationship (Neo4j)

| Element                | Fields                                | Meaning                                |
|------------------------|---------------------------------------|----------------------------------------|
| `User` node            | `id: string`                          | Identity referenced by a relationship  |
| `FOLLOWS` relationship | follower node -> followed-author node | A follower's relationship to an author |

The author is celebrity when the number of incoming `FOLLOWS` relationships is
greater than or equal to the configured threshold (default `10000`). Only
non-celebrity authors require follower-ID retrieval for push fanout.

This graph shape is a service read contract. The feature assumes the supplied
Neo4j graph is populated and current; it does not migrate or synchronize the
monolith's relational `relationships` table.

## User and UserSettings (PostgreSQL)

The schema follows `UserEntity` and `UserSettingsEntity` in the Modulith. Under
the snake-case physical naming strategy, `users` contains `id`, `username`, and
`avatar_url`; `user_settings` contains `user_id` and `visibility`. The settings
collections use `user_settings_muted_user_ids(user_id, muted_user_ids)` and
`user_settings_blocked_user_ids(user_id, blocked_user_ids)`.

The settings read model mirrors the existing `UserSettingsEntity` semantics:

| Field              | Type           | Required | Meaning                                    |
|--------------------|----------------|----------|--------------------------------------------|
| `user_id`          | string         | Yes      | Recipient ID and settings-row key          |
| `muted_user_ids`   | set of strings | No       | Authors muted by the recipient             |
| `blocked_user_ids` | set of strings | No       | Authors blocked by the recipient           |
| `visibility`       | string         | No       | Recipient visibility; defaults to `public` |

The service-owned mapping must match the supplied PostgreSQL schema. Fanout Service
uses read-only credentials and performs no DDL. A missing settings row allows
the recipient, matching the current monolith behavior.

## PostPublished and FanoutPostToUser

The existing event and delivery-message fields are unchanged:

- `PostPublished`: `event_id`, `post_id`, `author_id`, `created_at`.
- `FanoutPostToUser`: `post_id`, `recipient_id`, `created_at`.

Direct database reads feed the existing fanout decision. One delivery message is
created for each eligible recipient. Fanout Service publishes these messages
but does not consume them. The separate fanout worker owns delivery consumption
and timeline writes.

## Fanout Decision

1. Read incoming follower count for `author_id` from Neo4j.
2. If count meets the configured celebrity threshold, create no push work.
3. Otherwise read follower IDs from Neo4j.
4. Read settings for those IDs from PostgreSQL in bounded batches.
5. Exclude a recipient when the author appears in their muted or blocked set,
   or their visibility equals `private`, ignoring case.
6. Treat a recipient with no settings row as eligible.
7. Propagate failures from either required data source; do not substitute an
   empty result.
