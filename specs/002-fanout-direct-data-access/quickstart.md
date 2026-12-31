# Quickstart: Direct Fanout Data Access

## Prerequisites

- JDK 25 and Maven wrapper.
- The user's Compose environment provides RabbitMQ, Neo4j, and PostgreSQL.
- Fanout Service consumes the published-post queue and publishes to the
  delivery queue. A separate fanout worker owns delivery-queue consumption and
  feed writes.
- Neo4j is populated with current `User` nodes and `FOLLOWS` relationships as
  defined in [neo4j-relationship-read.md](contracts/neo4j-relationship-read.md).
- PostgreSQL contains the existing `user_settings` schema and collection tables.
- PostgreSQL contains current user and settings data before cutover. If the source data currently lives in MySQL,
  arrange migration and ongoing writer ownership outside Fanout Service; this service does not copy or synchronize data.
- Confirm PostgreSQL table, column, and collection-table names against the read mapping before enabling the service.
- Fanout Service has read-only Neo4j/PostgreSQL credentials and its RabbitMQ runtime
  settings.
- The direct cross-context read exception is approved and recorded.

The monolith has no Neo4j synchronization path in the current source. Confirm
graph freshness before running parity or cutover scenarios. This feature does
not modify monolith code, schemas, or data.

## Runtime Configuration

Supply settings through the Compose environment. Do not commit credentials.

```text
SPRING_NEO4J_URI
SPRING_NEO4J_AUTHENTICATION_USERNAME
SPRING_NEO4J_AUTHENTICATION_PASSWORD
SPRING_NEO4J_DATABASE
SPRING_DATASOURCE_URL
SPRING_DATASOURCE_USERNAME
SPRING_DATASOURCE_PASSWORD
SPRING_JPA_HIBERNATE_DDL_AUTO=none
RABBITMQ_HOST
RABBITMQ_PORT
RABBITMQ_VIRTUAL_HOST
RABBITMQ_USERNAME
RABBITMQ_PASSWORD
```

The PostgreSQL account must have `SELECT` privileges only on the settings tables
required by fanout. The Neo4j account must have graph-read privileges only.

## Validation

Run all Fanout Service tests with Java 25:

```bash
cd "Fanout Service"
export JAVA_HOME=/home/hayashing/.jdks/temurin-25.0.5.1
export PATH="$JAVA_HOME/bin:$PATH"
./mvnw test
```

With the Compose dependencies running and test data seeded:

1. Process an ordinary author's event and compare follower IDs, eligible
   recipients, and delivery payloads with the established behavior.
2. Test counts immediately below and at the celebrity threshold. At the
   threshold, verify no follower-list read or delivery task occurs.
3. Test public, muted, blocked, private, and missing-settings recipients.
4. Deny each database connection in turn. Verify processing fails and RabbitMQ
   retries/dead-letters the event rather than producing an empty success.
5. Verify the read-only credentials cannot mutate either data source.
6. Verify graph and user preference lookups issue no HTTP requests to another
   service. Verify Fanout Service publishes delivery messages without
   consuming that queue or calling a feed-write endpoint.

## Integration Boundary

The current monolith does not publish `PostPublished` to RabbitMQ. That gap
remains a prerequisite for end-to-end cutover. The separate fanout worker owns
delivery-queue consumption and feed writes; Fanout Service has no feed-write
HTTP dependency. Keep the monolith fanout active until event integration is
supplied separately.
