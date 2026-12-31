# Implementation Plan: Fanout REST Ingress and Cache-Aside Reads

**Branch**: `003-fanout-rest-cache` | **Date**: 2026-12-26 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/003-fanout-rest-cache/spec.md`

## Summary

Add a versioned REST handoff to Fanout for `PostPublished` events from Post Service and cache user/profile and
user-settings reads with a shared Redis cache-aside adapter. Keep Post creation and the public `CreatePostRequest`
response in Post Service. Preserve Fanout's RabbitMQ event listener and delivery-message contract. Copy the Modulith
OpenAPI document to the repository root as requested and keep the two contract copies synchronized. Fanout continues to
read PostgreSQL and Neo4j directly and does not call the Modulith.

## Technical Context

**Language/Version**: Java 25.

**Primary Dependencies**: Spring Boot 4.2.1, Spring WebMVC, Spring Data JPA, Spring Data Neo4j, Spring AMQP, Spring Boot
Data Redis, and Actuator.

**Storage**: PostgreSQL remains authoritative for user/profile and user-settings reads; Neo4j remains authoritative for
relationships; Redis is a shared derived-data cache; RabbitMQ remains the delivery-task publisher and existing
post-published input.

**Testing**: Existing Maven/JUnit 5 suite. This planning work does not create or run tests. The quickstart records
manual contract and dependency scenarios; additional tests require the user's explicit request under the project
constitution.

**Target Platform**: Existing Java service runtime, horizontally deployable behind a load balancer, with shared Redis,
PostgreSQL, Neo4j, and RabbitMQ dependencies.

**Project Type**: Existing Fanout web service plus repository-level API contract documentation.

**Performance Goals**: No latency SLO was provided. Cache hits must avoid the corresponding PostgreSQL read. Preserve
the current bounded settings-read batch size of 500 for cache misses.

**Constraints**: Post Service owns post persistence and public post creation. Fanout's HTTP handoff accepts
`PostPublished`, not `CreatePostRequest`. Keep existing RabbitMQ input and delivery payloads. User/settings source
records are assumed unchanged; no cache invalidation or source mutation is included. Cache failures must fall back to
PostgreSQL, while PostgreSQL failures on cache misses fail the handoff. The previously approved read-only cross-context
access exception remains limited to PostgreSQL/Neo4j reads; Fanout must not write to these stores.

**Scale/Scope**: Multiple Fanout instances behind a load balancer; cache user profiles and user settings by ID. Do not
change post persistence, user/settings ownership, follower selection, or external delivery worker behavior.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- **I. Domain-Aligned Modularity**: Pass with existing approved exception. Fanout remains a separate service. It uses a
  versioned `PostPublished` contract from Post Service and a Fanout-owned Redis namespace. PostgreSQL and Neo4j access
  remains read-only and within the exception already recorded in `specs/002-fanout-direct-data-access/plan.md`. Fanout
  does not call the Modulith.
- **II. Modular Monolith Before Service Extraction**: Pass. This feature extends the existing extracted Fanout service;
  it does not create another deployment. Post Service is an external integration dependency and remains the post owner.
- **III. Deliberate Polyglot Technology**: Pass. Keep Java 25/Spring Boot 4.2.1. A shared Redis cache is justified
  because local caches would diverge across load-balanced instances.
- **IV. Explicit Contracts and Data Ownership**: Pass with the documented read exception. The Fanout handoff is
  versioned and uses `PostPublished`; `CreatePostRequest` remains owned by Post Service. Keep the repository-root
  OpenAPI copy synchronized with the Modulith-local copy. Cache keys use a dedicated Fanout namespace and contain
  derived copies only.
- **V. Verifiable Quality and Operations**: Pass. Preserve validation and structured error behavior. Redis errors fall
  back to PostgreSQL and are logged; PostgreSQL or RabbitMQ failures return a retryable handoff failure. No tests are
  authored or run in this planning step, consistent with the constitution's test authorization rule.

**Gate status**: Pass. The PostgreSQL/Neo4j read-only ownership exception predates this feature and is recorded in
feature 002. No new source-data write exception is proposed.

## Phase 0: Research Summary

- Reuse the current `PostPublishedMessage` model and `FanoutApplicationService.onPostPublished` flow for the REST
  controller.
- Use a shared Redis cache because Fanout is load-balanced and the Modulith's existing `InMemoryCacheClient` is
  process-local.
- Use separate keys for user profiles and settings. Cache a distinct no-settings-row sentinel so absence preserves
  current eligibility.
- Treat Redis as optional: read cache first, read PostgreSQL on miss/error, populate cache on successful miss reads.
  User/settings are assumed immutable, so invalidation is out of scope.
- Fanout confirms delivery publications one recipient at a time. The handoff is at-least-once when Post Service retries;
  the external delivery worker must keep repeated `(recipient_id, post_id)` writes harmless.
- The Modulith contract already defines `CreatePostRequest`, `CreatePostResponse`, and `PostPublished`. Keep a root copy
  synchronized; define Fanout's new internal handoff separately in the feature contract.

See [research.md](research.md) for repository evidence and alternatives.

## Phase 1: Design

- [Data model](data-model.md): event, user profile, settings, cache entries, and delivery message.
- [REST handoff contract](contracts/fanout-postpublished-handoff.md): versioned Fanout endpoint, request schema, and
  response semantics.
- [Quickstart](quickstart.md): contract-copy check and manual dependency/handoff/cache validation scenarios.

## Project Structure

### Documentation (this feature)

```text
specs/003-fanout-rest-cache/
+-- plan.md
+-- research.md
+-- data-model.md
+-- quickstart.md
+-- contracts/
    +-- fanout-postpublished-handoff.md
```

### Source Code

```text
contracts/openapi.yaml                                   # synchronized copy of Modulith contract
News-Feed-System-Modulith/contracts/openapi.yaml          # existing Post Service/public contract source
News-Feed-Fanout-Service/
+-- pom.xml                                               # add shared Redis integration
+-- src/main/resources/application.yaml                  # Redis connection/cache settings
+-- src/main/java/com/example/fanout_service/
|   +-- api/PostPublishedController.java                 # internal REST handoff
|   +-- config/RedisCacheConfiguration.java               # cache names/serialization/TTL
|   +-- identity/                                         # cache-aside user and settings reads
|   +-- application/FanoutApplicationService.java         # unchanged fanout decision flow
|   +-- messaging/PostPublishedRabbitListener.java        # existing input remains supported
+-- src/test/java/com/example/fanout_service/             # no new tests without authorization
```

**Structure Decision**: Keep the handoff controller and cache adapter inside the existing Fanout service. Keep the Post
Service contract source where its Maven generator currently reads it, and add the requested byte-identical root copy.
The internal Fanout HTTP operation is documented in the feature contract, not folded into the public post-creation
route.

## Design Decisions

### REST handoff

- Endpoint: `POST /internal/v1/fanout/post-published`.
- Request: existing `PostPublished` shape (`event_id`, `post_id`, `author_id`, `created_at`).
- Success: `200 OK` only after all required delivery messages receive publisher confirms.
- Invalid request: `400 Bad Request`; no fanout work is published.
- Store or publisher failure: `503 Service Unavailable`; Post Service retries without changing the already successful
  public post response.
- Authentication/rate limiting: enforced at the trusted stateless service/API edge. The route is not a public
  post-creation endpoint.
- Existing RabbitMQ input stays enabled. Post Service sends each event over REST or RabbitMQ, not both.

### Cache-aside reads

- Use shared Redis with configurable connection settings from `spring.data.redis.*`.
- Keep profile and settings namespaces separate, for example `fanout:identity:v1:user:{id}` and
  `fanout:identity:v1:settings:{id}`.
- Read Redis first. On miss, use existing PostgreSQL repositories, preserve the 500-ID settings batches, then cache the
  result.
- Represent no settings row explicitly. Do not conflate a missing row with Redis/serialization errors.
- Redis read/write errors log a structured fallback and do not fail processing when PostgreSQL is available. PostgreSQL
  errors on a miss fail processing.
- Use a configurable 1-hour default TTL for memory management; because source data is assumed unchanged, expiry only
  causes another authoritative read and does not define correctness.
- Put cache-aside behavior around both `UserRepository` and `UserSettingsRepository`. The current push-eligibility flow
  needs settings only, so do not issue extra profile reads just to warm cache or add profile-dependent filtering. Any
  profile lookup that Fanout does perform uses the profile cache.

### Handoff retry and duplicates

Fanout's current flow publishes per-recipient messages sequentially. A transient failure can occur after some messages
have been confirmed. Post Service needs durable retry for failed handoffs and must not report the already-created post
as a failed create. Retried events can republish already-confirmed tasks. The external delivery worker must make
repeated `(owner_id, post_id)` writes idempotent. This capability is not verified in this repository and is a rollout
prerequisite. This feature does not add a Fanout event ledger because the approved identity database access is
read-only.

## Post-Design Constitution Check

- **I**: Pass; existing read-only cross-context exception is unchanged, cache namespace is Fanout-owned, and REST is a
  contract-based service boundary.
- **II**: Pass; no new service is created; Post Service remains an external producer and owner.
- **III**: Pass; existing Java/Spring stack is retained and Redis is justified by multi-instance cache sharing.
- **IV**: Pass with recorded read-only exception; public and internal message shapes are documented, root contract
  copies are synchronized, and no source store is written.
- **V**: Pass; cache fallback and dependency failures are observable. Manual quickstart scenarios document behavior;
  test creation remains gated on explicit user authorization.

**Post-design gate status**: Pass. No new unresolved constitution violation was found.

## Complexity Tracking

No new constitution violation. The root API contract copy and shared Redis instance add operational upkeep, documented
by the synchronization check and optional-cache fallback behavior.