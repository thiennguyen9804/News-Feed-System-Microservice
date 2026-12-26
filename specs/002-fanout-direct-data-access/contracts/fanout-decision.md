# Fanout Decision Contract

The existing `PostPublished` event and `FanoutPostToUser` delivery payload do
not change.

1. Use the Neo4j contract to determine celebrity status. The threshold remains
   configurable and defaults to `10000`; `count >= threshold` skips push fanout.
2. For a non-celebrity author, read follower IDs from Neo4j.
3. Use the PostgreSQL contract to filter candidate recipients.
4. Publish one unchanged `FanoutPostToUser` message per eligible recipient to
   the delivery queue for the separate fanout worker.
5. If a required read or publish fails, fail event processing so configured
   RabbitMQ retry and dead-letter behavior can act.

Fanout Service consumes `PostPublished` events and publishes delivery messages.
It does not consume the delivery queue or perform feed writes. The separate
fanout worker consumes delivery messages and owns feed writes. Notifications,
public APIs, event schema, and monolith source remain unchanged.
