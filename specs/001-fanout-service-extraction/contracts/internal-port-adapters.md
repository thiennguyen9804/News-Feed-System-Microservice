# Private Service Contracts for Existing Ports

Fanout Service cannot call the monolith's Java interfaces across a process
boundary. Add authenticated, private transport adapters that preserve these
port semantics. They are not public API routes and are not added to the public
OpenAPI document.

## SocialGraphPort

- `GET /internal/fanout/social-graph/{author_id}/celebrity` returns the current
  `isCelebrity(author_id)` result.
- `GET /internal/fanout/social-graph/{author_id}/followers` returns the current
  `getFollowerIds(author_id)` IDs.
- Reads use the monolith-owned relationship repository. Fanout Service does not
  read Neo4j or relational tables directly.

## UserQueryPort

- `POST /internal/fanout/eligible-recipients`
- Request: `{ "author_id": "...", "recipient_ids": ["..."] }`
- Response: `{ "eligible_recipient_ids": ["..."] }`
- Preserve existing mute, block, and `private` visibility filtering.

## FeedWritePort

- `POST /internal/fanout/feed-timeline/entries`
- Request: `{ "owner_id": "...", "post_id": "...", "created_at": "..." }`
- Success: `204 No Content`.
- The monolith applies its configured timeline cap and atomically updates its
  current cache. Duplicate `(owner_id, post_id)` requests are no-ops.
- Other failures return an error; the client must not convert them to success.

Authenticate these private routes with the existing service-to-service
mechanism. If none exists, add a narrowly scoped service credential supplied
through runtime secrets. Do not expose these routes through the public API edge.
