# Quickstart: Fanout REST Ingress and Cache-Aside Reads

## Prerequisites

- Java 25 and the Fanout Service Maven wrapper.
- PostgreSQL and Neo4j are available with the schemas/data documented in feature 002.
- A shared Redis instance is available to all Fanout Service instances.
- RabbitMQ is available for the existing input and delivery queues.
- Post Service can call the Fanout REST endpoint through the trusted service/API edge.
- Verify that the external delivery worker has idempotent feed writes for repeated `(recipient_id, post_id)` tasks
  before Post Service retries failed handoffs.
- User and user-settings source data remain unchanged for the duration of this feature.

## Contract Preparation

Copy the Modulith OpenAPI contract to the repository root as `contracts/openapi.yaml`. Keep it identical to
`News-Feed-System-Modulith/contracts/openapi.yaml` so `CreatePostRequest`, `CreatePostResponse`, and shared entity
schemas have one consistent definition. The Fanout handoff itself is documented
in [fanout-postpublished-handoff.md](contracts/fanout-postpublished-handoff.md).

Check the two source copies before validation:

```powershell
$left = (Get-FileHash contracts/openapi.yaml -Algorithm SHA256).Hash
$right = (Get-FileHash News-Feed-System-Modulith/contracts/openapi.yaml -Algorithm SHA256).Hash
if ($left -ne $right) { throw 'OpenAPI contract copies are out of sync.' }
```

## Runtime Configuration

Provide connection settings without committing credentials:

```text
SPRING_DATA_REDIS_HOST
SPRING_DATA_REDIS_PORT
SPRING_DATA_REDIS_PASSWORD
FANOUT_IDENTITY_CACHE_TTL=PT1H
SPRING_DATASOURCE_URL
SPRING_DATASOURCE_USERNAME
SPRING_DATASOURCE_PASSWORD
SPRING_NEO4J_URI
SPRING_NEO4J_AUTHENTICATION_USERNAME
SPRING_NEO4J_AUTHENTICATION_PASSWORD
RABBITMQ_HOST
RABBITMQ_PORT
RABBITMQ_VIRTUAL_HOST
RABBITMQ_USERNAME
RABBITMQ_PASSWORD
```

## Run and Validate

Run Fanout Service with Java 25:

```powershell
cd News-Feed-Fanout-Service
./mvnw spring-boot:run
```

Then verify these scenarios against the running dependencies:

1. Post Service receives a valid `CreatePostRequest` from the Load Balancer, persists the post, and returns the existing
   post-created response.
2. Post Service sends one `PostPublished` event to `/internal/v1/fanout/post-published`; Fanout returns success after
   all delivery messages are broker-confirmed.
3. Invalid `PostPublished` fields produce `400` and no delivery messages.
4. Repeating an identity lookup after a successful cache fill uses the shared cache and does not query PostgreSQL for
   that data.
5. On a cache miss, PostgreSQL supplies the value and Fanout populates the cache. A missing settings row stays eligible.
6. If Redis is unavailable, Fanout falls back to PostgreSQL. If PostgreSQL is unavailable on a cache miss, Fanout
   returns a failure and does not report a successful fanout.
7. The existing RabbitMQ input path still processes its events, and Post Service does not send the same event over both
   REST and RabbitMQ.

## Operational Behavior

Redis is a performance dependency, not the source of truth. Cache failures are logged and fall back to PostgreSQL. A
PostgreSQL or RabbitMQ failure during an HTTP handoff is returned as a retryable failure; a retry may repeat tasks
already confirmed before the failure, so the external delivery worker must keep its feed write idempotent.

Identity cache keys use the versioned user and settings namespaces in
[data-model.md](data-model.md). `FANOUT_IDENTITY_CACHE_TTL` defaults to `PT1H`.
A cache write failure does not discard a successful PostgreSQL result.
