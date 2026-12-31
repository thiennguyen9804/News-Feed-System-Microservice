# Research: Fanout REST Ingress and Cache-Aside Reads

## Decisions

### Keep post creation in Post Service and add a Fanout handoff endpoint

- **Decision**: Post Service remains responsible for the public `CreatePostRequest` flow and post persistence. After a
  post is created, it sends the existing `PostPublished` payload to a versioned internal REST endpoint on Fanout. Fanout
  reuses `FanoutApplicationService` and its existing delivery publisher. The existing RabbitMQ input remains supported,
  with each event sent over one transport only.
- **Rationale**: The OpenAPI contract already distinguishes `CreatePostRequest`/`CreatePostResponse` from the
  `PostPublished` event. The former lacks the post ID, author ID, and creation time Fanout needs. Reusing
  `PostPublished` preserves the existing handoff shape and keeps Post ownership outside Fanout.
- **Alternatives considered**: Accepting `CreatePostRequest` in Fanout was rejected because that would move post
  creation or require Fanout to call Post Service. Replacing the RabbitMQ listener was rejected because the feature asks
  to add a REST service handoff while existing consumers may still use RabbitMQ.

### Use a shared Redis cache for cache-aside identity reads

- **Decision**: Use a shared Redis-backed cache with separate versioned namespaces for user profiles and user settings.
  On a hit, return the cached value. On a miss, read PostgreSQL and populate Redis after a successful read. Cache the
  no-settings-row outcome explicitly. Cache errors fall through to PostgreSQL; PostgreSQL errors on a miss fail fanout.
- **Rationale**: Fanout can run in multiple instances behind a load balancer, so a process-local cache would not be
  shared across instances. The Modulith's existing `InMemoryCacheClient` is process-local. Redis is supported by the
  current Spring Boot line through Spring Data Redis and `spring.data.redis.*` connection properties.
  See [Spring Boot NoSQL support](https://docs.spring.io/spring-boot/reference/data/nosql.html)
  and [Spring Boot caching](https://docs.spring.io/spring-boot/reference/io/caching.html).
- **Alternatives considered**: A process-local cache was rejected because different Fanout instances would see
  independent entries. Reading PostgreSQL for every request was rejected because it does not meet the requested
  cache-aside behavior. Cache invalidation was rejected for this feature because the requester confirmed user and
  settings data will not change.

### Share contract definitions without changing Post Service's public request

- **Decision**: Copy `News-Feed-System-Modulith/contracts/openapi.yaml` to repository-root `contracts/openapi.yaml` and
  keep the two copies synchronized. Post Service continues to use `CreatePostRequest` and `CreatePostResponse`; Fanout's
  internal handoff contract references the existing `PostPublished` schema.
- **Rationale**: The Modulith contract already defines all three schemas, and the user explicitly requested a root copy
  for reuse. Fanout does not currently use OpenAPI code generation. A separate feature contract documents the internal
  handoff without changing the public `POST /v1/me/feed` semantics.
- **Alternatives considered**: Defining a second `CreatePostRequest` schema in Fanout was rejected because it would
  duplicate and conflate post creation with fanout handoff. Moving the existing Modulith contract was rejected because
  the Modulith's Maven build currently reads its local `contracts/openapi.yaml`.

### Use at-least-once handoff semantics

- **Decision**: Fanout returns success only after all required delivery publications receive broker confirmation. A
  failed handoff is retryable by Post Service. Repeated delivery messages must be harmless at the downstream worker's
  `(recipient_id, post_id)` feed-write boundary.
- **Rationale**: Fanout publishes one delivery task per recipient and may fail after earlier tasks have already been
  confirmed. The service currently has no durable event-level processing ledger, and its user/settings database
  credentials are read-only. The external fanout worker owns feed writes. Repeated-append idempotency is not verified in
  this repository; the earlier T020 refers to the Modulith feed writer, not the external worker.
- **Alternatives considered**: A Fanout-side durable deduplication ledger was rejected for this feature because it would
  add a persistent write store and exceed the approved read-only data-access boundary. Treating the HTTP handoff as
  exactly-once was rejected because a network timeout can happen after some delivery tasks were published.

## Verified Repository Evidence

| Evidence                                                                                                                                                       | Observation                                                                                                                                        | Design consequence                                                                                    |
|----------------------------------------------------------------------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------------|
| `News-Feed-System-Modulith/contracts/openapi.yaml`                                                                                                             | Defines `CreatePostRequest`, `CreatePostResponse`, `PostPublished`, and `FanoutPostToUser`.                                                        | Post Service keeps the request/response schemas; Fanout uses `PostPublished` for its handoff.         |
| `News-Feed-System-Modulith/pom.xml`                                                                                                                            | OpenAPI Generator reads the Modulith-local `contracts/openapi.yaml`.                                                                               | Keep that copy present and synchronized with the requested repository-root copy.                      |
| `News-Feed-System-Modulith/src/main/java/com/example/newsfeedsystemdesign/modules/post/PostCommandPort.java`                                                   | Post Service persists the post, creates a `PostPublished` event from event ID, post ID, user ID, and timestamp, then returns `CreatePostResponse`. | The REST handoff must happen only after successful post creation and carry the resulting event data.  |
| `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/messaging/PostPublishedMessage.java`                                                        | Validates event ID, post ID, author ID, and creation time; its JSON fields match `PostPublished`.                                                  | Reuse the current message model for REST input rather than inventing a DTO.                           |
| `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/messaging/PostPublishedRabbitListener.java` and `application/FanoutApplicationService.java` | Rabbit listener delegates to `FanoutApplicationService.onPostPublished`.                                                                           | REST controller delegates to the same application flow; both transports remain distinct entry points. |
| `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/messaging/RabbitFanoutTaskPublisher.java`                                                   | Waits for a Rabbit publisher confirm for each recipient task.                                                                                      | Handoff success follows confirmed task publication; partial publication is possible before an error.  |
| `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/identity/PostgreSqlUserSettingsReader.java` and repositories                                | Current recipient settings reads go directly to PostgreSQL in batches of 500. User profile and settings repositories already exist.                | Put cache-aside behavior around repository reads and preserve bounded settings batches.               |
| `News-Feed-System-Modulith/src/main/java/com/example/newsfeedsystemdesign/shared/CacheClient.java` and `docs/ARCHITECTURE.md`                                  | The existing Modulith cache client is in-memory and not shared by multiple instances.                                                              | Use a shared cache provider for horizontally scaled Fanout instances.                                 |
| `News-Feed-Fanout-Service/pom.xml`                                                                                                                             | Fanout already includes Spring WebMVC, JPA, Neo4j, RabbitMQ, and Actuator; no cache dependency is present.                                         | Add only the cache dependency and configuration required for shared cache-aside reads.                |

## Risks and Prerequisites

- Post Service is an external service in this repository context. Its REST call, retry policy, and Load Balancer route
  must be integrated by its owner.
- A failed Fanout request may follow partial delivery publication. The external delivery worker must remain idempotent
  for repeated `(recipient_id, post_id)` writes.
- User/settings immutability is a feature assumption. If the source data starts changing, cache invalidation or a
  bounded freshness policy must be designed before rollout.
- The repository-root OpenAPI copy can drift from the Modulith-local file; quickstart validation must compare them.
- Redis is an optional performance dependency. PostgreSQL remains authoritative and Fanout must continue when Redis is
  unavailable.

## External References

- Spring Boot, [Working with NoSQL Technologies](https://docs.spring.io/spring-boot/reference/data/nosql.html): Redis
  support and `spring.data.redis.*` configuration.
- Spring Boot, [Caching](https://docs.spring.io/spring-boot/reference/io/caching.html): cache abstraction and Redis
  cache configuration.