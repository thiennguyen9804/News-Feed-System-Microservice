# Research: Fanout Service Extraction

## Decisions

### Extract only the fanout bounded context

- **Decision**: Move both handlers in `FanoutOrchestrator` into the existing
  Fanout Service. Keep post creation and notification handling in the monolith.
- **Rationale**: The orchestrator consumes `PostPublished`, skips push work for
  celebrities, filters followers, emits one `FanoutPostToUser` per eligible
  recipient, and writes each task through `FeedWritePort`. `NotificationListener`
  is a separate local consumer and must remain active.
- **Alternatives considered**: Moving the entire post or notification flow was
  rejected because it exceeds this feature's scope and changes unrelated behavior.

### Use RabbitMQ for service-boundary events and delivery work

- **Decision**: Send the unchanged `PostPublished` payload to a durable RabbitMQ
  queue. Fanout Service consumes it and sends unchanged `FanoutPostToUser`
  messages to its delivery queue. Use publisher confirms and manual consumer
  acknowledgement after successful handoff.
- **Rationale**: The current monolith uses `ApplicationEventPublisher`,
  `@EventListener`, and `@Async`; no RabbitMQ publisher or consumer is configured
  there. The existing Fanout Service already declares RabbitMQ dependencies.
  Spring Modulith JPA dependencies are present in the monolith, so use its
  persistent event-publication mechanism for the relay and verify retry behavior
  with an integration test.
- **Alternatives considered**: Keeping local Spring events cannot cross the
  process boundary. Changing the event's fields or publishing clients' public
  API was rejected.

### Adapt existing ports instead of accessing databases directly

- **Decision**: Add private internal transport adapters for the current
  `SocialGraphPort`, `UserQueryPort`, and `FeedWritePort`, with typed clients in
  Fanout Service. Keep public `/v1/me/feed` endpoints unchanged.
- **Rationale**: These ports are currently in-process Java interfaces backed
  by monolith repositories and cache. No internal network endpoints exist.
  Direct JPA, Neo4j, or Redis access from Fanout Service would bypass module
  ownership and change the source of truth.
- **Alternatives considered**: Importing monolith classes into Fanout Service
  is impossible across processes. Connecting directly to its JPA tables or
  cache was rejected by the constitution.

### Preserve current storage; defer Neo4j and Redis adoption

- **Decision**: Keep JPA-backed social graph/settings and
  `InMemoryCacheClient`-backed feed timelines unchanged. Do not use Neo4j or
  Redis as replacements in this feature.
- **Rationale**: The monolith has no Neo4j, Redis, or RabbitMQ runtime
  configuration. Its social graph is backed by `RelationshipRepository`; its
  feed timeline is process-local and volatile. Switching these stores would
  change persistence, restart, and multi-instance behavior. The target service's
  dependency declarations alone do not prove configured data or existing
  infrastructure.
- **Alternatives considered**: Migrating relationship data to Neo4j or timelines
  to Redis was rejected as a separate storage migration with broader behavior
  and operational impact.

### Preserve existing decision rules exactly

- **Decision**: Keep the celebrity threshold at the existing configured value (default `10000`), skip push fanout for
  celebrities, and preserve the current
  recipient filter and timeline ordering/cap.
- **Rationale**: `SocialGraphService.isCelebrity` uses `>=` against the
  configured threshold. `UserQueryService.canReceivePostFrom` excludes muted
  and blocked authors and recipients whose visibility is `private`; it does not
  apply a separate `followers_only` rule. `FeedWriteService` caps at the
  configured size (default `1000`) and sorts newest first.
- **Alternatives considered**: Adding new visibility or celebrity behavior was
  rejected because this is a code extraction, not a behavior redesign.

### Make feed writes safe under RabbitMQ redelivery

- **Decision**: Preserve the existing `FeedWritePort` operation and first-write
  result, but make repeated `(owner_id, post_id)` writes idempotent in its
  existing cache update. Use the same key as the delivery message identity.
- **Rationale**: RabbitMQ may redeliver after a consumer or acknowledgement
  failure. The current in-memory timeline append does not deduplicate, so
  redelivery would otherwise create duplicate visible entries and fail SC-003.
  The update is atomic per owner; deduplication changes only repeated writes.
- **Alternatives considered**: A service-local in-memory dedup map is lost on
  restart. A Redis-backed timeline or dedup store changes storage behavior and
  is out of scope.

## Verified Repository Evidence

| Evidence                                                                                                                   | Observation                                                                                                                              | Design consequence                                                                         |
|----------------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------|
| `NewsFeedSystemDesign/src/main/java/com/example/newsfeedsystemdesign/modules/fanout/FanoutOrchestrator.java:25-41`         | Two asynchronous local event handlers process per-user work and `PostPublished`.                                                         | Move both handlers; use RabbitMQ for cross-process delivery.                               |
| `NewsFeedSystemDesign/src/main/java/com/example/newsfeedsystemdesign/modules/post/PostCommandPort.java:29-45`              | Post creation saves post/cache state, then publishes `PostPublished` locally.                                                            | Add a relay without replacing local event publication.                                     |
| `NewsFeedSystemDesign/src/main/java/com/example/newsfeedsystemdesign/modules/notification/NotificationListener.java:10-25` | Notification logging independently consumes the same local event.                                                                        | Keep this listener in the monolith.                                                        |
| `NewsFeedSystemDesign/src/main/java/com/example/newsfeedsystemdesign/modules/socialgraph/SocialGraphPort.java:9-36`        | Port is implemented locally with `RelationshipRepository`.                                                                               | Keep data ownership in the monolith and expose a private adapter.                          |
| `NewsFeedSystemDesign/src/main/java/com/example/newsfeedsystemdesign/modules/identity/UserQueryPort.java:12-45`            | Eligibility filtering uses local user settings and repositories.                                                                         | Keep the filter behavior behind a private adapter.                                         |
| `NewsFeedSystemDesign/src/main/java/com/example/newsfeedsystemdesign/modules/feed/FeedWritePort.java:13-35`                | Feed writes mutate a local cache and trim to a configured cap.                                                                           | Keep the cache owner in the monolith; make retry writes idempotent.                        |
| `NewsFeedSystemDesign/src/main/java/com/example/newsfeedsystemdesign/shared/CacheClient.java:11-38`                        | The only cache adapter is process-local `ConcurrentHashMap`.                                                                             | Redis is not a behavior-preserving drop-in for this extraction.                            |
| `NewsFeedSystemDesign/src/main/java/com/example/newsfeedsystemdesign/shared/NewsFeedProperties.java:15-24`                 | Defaults are celebrity threshold `10000` and timeline cap `1000`.                                                                        | Preserve both defaults and configurability.                                                |
| `NewsFeedSystemDesign/contracts/openapi.yaml`                                                                              | `PostPublished` and `FanoutPostToUser` schemas define the current fields.                                                                | Preserve payloads; document Rabbit transport separately.                                   |
| `Fanout Service/pom.xml` and `Fanout Service/src/main/resources/application.yaml`                                          | Target uses Java 25 / Spring Boot 4.2.1 and declares RabbitMQ, Neo4j, and Redis dependencies; runtime config only names the application. | Use the existing Java/RabbitMQ target; do not infer that Neo4j or Redis is configured.     |
| `NewsFeedSystemDesign/pom.xml` and its `src/main/resources/`                                                               | Monolith has Spring Modulith JPA but no RabbitMQ, Neo4j, or Redis integration/configuration.                                             | Reuse persistent event publication support; keep infrastructure provisioning out of scope. |

Graphify built `graphify-out/graph.json` for `NewsFeedSystemDesign` and returned
the fanout, port, timeline, event, and test relationships. The graph contains
878 nodes and 1,720 edges. The report notes that semantic-agent token usage was
not reported; its token count is not a measured cost. AST extraction skipped
two SQL files because the optional SQL parser is not installed; the Java fanout
symbols used for this plan were extracted and source-verified.

## Validation Risks

- The local runtime has JDK 21, while both projects target Java 25. Run Maven
  validation with JDK 25.
- RabbitMQ must already be provisioned and reachable. Do not add deployment
  files or infrastructure in this feature.
- Verify Spring Modulith's persistent publication registry records and retries
  the Rabbit relay before marking the event handoff reliable.
- Neo4j and Redis are explicitly deferred. A follow-up storage migration is
  required before either becomes authoritative for current Social Graph or Feed
  data.
