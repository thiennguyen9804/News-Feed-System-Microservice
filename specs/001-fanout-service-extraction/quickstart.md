# Quickstart: Fanout Service Extraction

## Prerequisites

- JDK 25.
- RabbitMQ is provisioned and reachable through the environment variables below.
- `NEWSFEED_INTERNAL_SERVICE_TOKEN` is configured for the private-port client.
- Redis and Neo4j are not used by this service-only extraction.

## Scope and Integration Prerequisite

This implementation changes only `Fanout Service`. The monolith currently
publishes `PostPublished` as a local Spring event and does not expose the private
fanout endpoints in `contracts/internal-port-adapters.md`. Those endpoints and
the RabbitMQ publisher are intentionally not added here. Keep the monolith's
existing fanout active; do not run both implementations against live traffic.
End-to-end cutover requires a separately approved event publisher and private
port provider.

The current monolith feed write is not idempotent. Broker redelivery can repeat
a timeline append until the monolith or an external adapter provides an
idempotent write contract. This change does not claim exactly-once delivery.

Required runtime settings:

```text
RABBITMQ_HOST
RABBITMQ_PORT
RABBITMQ_VIRTUAL_HOST
RABBITMQ_USERNAME
RABBITMQ_PASSWORD
NEWSFEED_INTERNAL_BASE_URL
NEWSFEED_INTERNAL_SERVICE_TOKEN
```

## Build and Run Tests

Run the service test suite:

```bash
cd "Fanout Service" && ./mvnw test
```

The test profile disables broker connections. Broker integration tests require
the RabbitMQ Compose environment and are not run by this command.

## Deferred End-to-End Scenarios

1. Provide the monolith-side RabbitMQ publisher and private adapters through a
   separately approved change.
2. Publish a normal user's post and compare eligible recipients and
   `FanoutPostToUser` payloads with the baseline.
3. Verify celebrity, filtered-recipient, notification, and public API behavior.
4. Redeliver events and tasks after an idempotent feed-write contract exists.

## Expected Result

Fanout Service tests pass and the service is ready to consume the established
message contracts. This service-only change does not switch production traffic
or remove the monolith consumer.
