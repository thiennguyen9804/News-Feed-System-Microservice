# Neo4j Relationship Read Contract

Fanout Service directly reads Neo4j. No Social Graph service request is made.
The connection uses a read-only Neo4j account.

## Graph Shape

- Nodes use the `User` label and a string `id` property.
- `(:User {id: followerId})-[:FOLLOWS]->(:User {id: authorId})` represents a
  follower relationship.
- The supplied graph must contain current relationships before fanout handles
  events. This feature does not write or synchronize the graph.

## Reads

For each `PostPublished.author_id`:

1. Count incoming `FOLLOWS` edges.
2. If the count is greater than or equal to the configured celebrity threshold,
   return the celebrity decision and do not fetch follower IDs.
3. Otherwise, return the IDs of users whose `FOLLOWS` edge points to the
   author.

IDs are strings. No ordering guarantee is added. Query errors propagate to the
RabbitMQ listener so the event remains retryable.

## Ownership and Scope

Fanout Service performs no graph writes, schema creation, or migrations.
Neo4j's data population and synchronization are external prerequisites.
