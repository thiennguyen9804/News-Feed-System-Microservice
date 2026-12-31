# Tasks: Fanout REST Ingress and Cache-Aside Reads

**Input**: Design documents from `specs/003-fanout-rest-cache/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/`

**Tests**: No test-file tasks. The constitution requires an explicit user request before agents create or modify tests.
Story criteria below are manual acceptance checks.

**Organization**: Tasks are grouped by user story. Changes target `News-Feed-Fanout-Service/` and the requested
repository-root OpenAPI copy. Post Service handoff code and Load Balancer routing remain external owner prerequisites
per `plan.md`.

## Phase 1: Setup

**Purpose**: Provide the shared API contract source used by Post Service and the Fanout handoff documentation.

- [X] T001 Copy `News-Feed-System-Modulith/contracts/openapi.yaml` byte-for-byte to repository-root
  `contracts/openapi.yaml`; preserve the Modulith-local source

## Phase 2: Foundational

**Purpose**: No additional shared code prerequisites. The existing Fanout project, PostgreSQL repositories, event model,
and delivery publisher are in place.

**External prerequisite**: Post Service must call the Fanout endpoint only after successful persistence, retry retryable
handoff failures without changing the successful create response, and use either REST or RabbitMQ for each event. The
trusted API edge must route and protect the internal endpoint. These components are owned outside the Fanout
implementation scope in `plan.md`.

## Phase 3: User Story 1 - Hand Off Published Posts to Fanout (Priority: P1) - MVP

**Goal**: Accept validated `PostPublished` events over versioned REST and reuse the established fanout and delivery
publisher flow.

**Independent Test**: Send a valid `PostPublished` request and confirm success follows delivery publisher confirms. Send
a malformed or incomplete payload and confirm `400` with no delivery work. Cause a required read or publisher failure
and confirm retryable `503`. The Post Service and trusted-edge integration remain external prerequisites.

### Implementation for User Story 1

- [X] T002 [P] [US1] Add `POST /internal/v1/fanout/post-published` in
  `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/api/PostPublishedController.java`; bind the
  existing message shape, validate `PostPublished.event_id`, `PostPublished.post_id`, `PostPublished.author_id`, and
  `PostPublished.created_at` per `data-model.md`, delegate to `FanoutApplicationService`, return `200` after successful
  publication, `400` for invalid input, and `503` for required read or publish failures

**Checkpoint**: Fanout accepts the internal event shape, keeps the RabbitMQ input available, and returns status only
after the existing fanout flow completes.

## Phase 4: User Story 2 - Reuse Cached User and Settings Reads (Priority: P1)

**Goal**: Use shared Redis cache-aside reads for user profiles and settings while preserving existing recipient
decisions and PostgreSQL fallback behavior.

**Independent Test**: With Redis and PostgreSQL data seeded, confirm cache hits skip the matching PostgreSQL lookup;
misses return and cache the database value; a missing settings row remains eligible; Redis failure falls back to
PostgreSQL; and PostgreSQL failure on a cache miss fails processing.

### Implementation for User Story 2

- [X] T003 [P] [US2] Add Spring Data Redis to `News-Feed-Fanout-Service/pom.xml` and configure shared Redis connection
  properties plus `FANOUT_IDENTITY_CACHE_TTL` defaulting to `PT1H` in
  `News-Feed-Fanout-Service/src/main/resources/application.yaml`
- [X] T004 [US2] Configure the shared Redis adapter, versioned `CacheEntry` key prefixes, JSON serialization, TTL, and
  cache-operation error handling in
  `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/config/RedisCacheConfiguration.java` and
  `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/identity/IdentityReadCache.java`
- [X] T005 [P] [US2] Add a cache-aside user-profile reader in
  `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/identity/CachedUserProfileReader.java` with a cache
  value in `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/identity/CachedUserProfile.java`; map
  `UserProfile.id`, `UserProfile.username`, and nullable `UserProfile.avatar_url` from `data-model.md`, and fall back to
  `UserRepository` on Redis misses or errors without adding profile reads to fanout eligibility
- [X] T006 [P] [US2] Update
  `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/identity/PostgreSqlUserSettingsReader.java` with a
  cache value in `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/identity/CachedUserSettings.java`;
  read `CacheEntry` keys before PostgreSQL, fetch misses through existing `UserSettingsRepository` batches of 500, cache
  settings and an explicit no-row sentinel, and preserve `UserSettings.user_id`, `UserSettings.muted_user_ids`,
  `UserSettings.blocked_user_ids`, and `UserSettings.visibility` behavior from `data-model.md`; Redis errors fall back
  to PostgreSQL and PostgreSQL errors propagate

**Checkpoint**: Cached and uncached reads preserve the same eligibility result. Redis outages do not become missing
data, and PostgreSQL failures on misses do not produce successful fanout.

## Phase 5: Polish and Cross-Cutting Concerns

**Purpose**: Keep the operator run guide aligned with the implemented cache and handoff behavior.

- [X] T007 Update Redis runtime settings, cache-hit/miss behavior, fallback behavior, and external Post Service/API-edge
  prerequisites in `specs/003-fanout-rest-cache/quickstart.md`

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: T001 creates the root contract copy.
- **Foundational (Phase 2)**: No shared code tasks. External Post Service and API-edge work must exist for end-to-end
  cutover.
- **US1 (Phase 3)**: T002 depends on T001 for the shared contract reference.
- **US2 (Phase 4)**: T003 can start after setup. T004 depends on T003. T005 and T006 depend on T004 and can run in
  parallel because they use separate files.
- **Polish (Phase 5)**: T007 follows US1 and US2 so the guide matches the completed behavior.

### User Story Dependencies

- **US1 (P1)**: Starts after setup; independent of US2.
- **US2 (P1)**: Starts after setup; independent of US1.
- Both stories can proceed in parallel after T001, subject to available capacity.

### Parallel Opportunities

- T002 and T003 use separate files and can run in parallel after T001.
- T005 and T006 use separate files and can run in parallel after T004.

## Parallel Examples

```text
After T001:
Task: T002 Fanout REST ingress in News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/api/PostPublishedController.java
Task: T003 Redis dependency and runtime settings in News-Feed-Fanout-Service/pom.xml and News-Feed-Fanout-Service/src/main/resources/application.yaml

After T004:
Task: T005 User profile cache-aside reader in News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/identity/CachedUserProfileReader.java
Task: T006 Settings cache-aside reader in News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/identity/PostgreSqlUserSettingsReader.java
```

## Implementation Strategy

### MVP First

1. Complete T001 and T002 to expose the Fanout REST handoff.
2. Verify the Post Service and trusted-edge prerequisites with their owners before end-to-end cutover.
3. Complete US2 to add shared cache-aside reads without changing eligibility.
4. Update the quickstart after both stories are complete.

### Incremental Delivery

1. Publish the root OpenAPI contract copy and deliver the Fanout REST endpoint.
2. Add Redis configuration and profile/settings cache-aside reads.
3. Verify the manual cache and handoff scenarios in `quickstart.md` when the user requests verification.

## Notes

- Do not create, modify, or generate test files until the user explicitly asks.
- Keep Post Service post creation and the public `CreatePostRequest`/response contract unchanged.
- Do not write to PostgreSQL or Neo4j. Cache data is derived and can be discarded.
- Do not add cache invalidation or source mutation; the feature assumes user and settings records remain unchanged.
- Keep the existing RabbitMQ `PostPublished` input and delivery message contract. Submit each event through one input
  transport only.
- External delivery-worker idempotency for repeated `(recipient_id, post_id)` writes remains a rollout prerequisite.
