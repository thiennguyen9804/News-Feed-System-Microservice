---
description: "Implementation tasks for Fanout Service extraction"
---

# Tasks: Fanout Service Extraction

**Input**: Design documents from `specs/001-fanout-service-extraction/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`,
`contracts/`, and `quickstart.md`

**Tests**: Required by FR-009. Write focused tests before implementation and
verify they fail against the missing behavior.

**Organization**: Tasks are grouped by the three prioritized user stories.

## Phase 1: Setup

**Purpose**: Configure the existing Fanout Service for RabbitMQ and the
documented private-port contract. Monolith providers are out of scope.

- [X] T001 Add environment-backed RabbitMQ and private-port connection settings in
  `Fanout Service/src/main/resources/application.yaml`; do not commit credentials.
- [X] T002 Declare durable `PostPublished` and `FanoutPostToUser` queues and JSON message conversion in
  `Fanout Service/src/main/java/com/example/fanout_service/config/FanoutRabbitConfiguration.java`.

## Phase 2: Foundational

**Purpose**: Establish the message and private-port boundaries required by
both P1 stories.

- [X] T003 Create `PostPublishedMessage.java` in `Fanout Service/src/main/java/com/example/fanout_service/messaging/`;
  preserve required fields and types from `data-model.md`: `PostPublished.event_id`, `PostPublished.post_id`,
  `PostPublished.author_id`, and `PostPublished.created_at`.
- [ ] T004 Add authenticated private handlers for social-graph, eligible-recipient, and feed-write operations in
  `NewsFeedSystemDesign/src/main/java/com/example/newsfeedsystemdesign/edge/internal/FanoutInternalController.java`; map
  IDs and timestamps to `data-model.md`: `PostPublished.author_id`, `FanoutPostToUser.post_id`,
  `FanoutPostToUser.recipient_id`, `FanoutPostToUser.created_at`, `TimelineEntry.post_id`, and
  `TimelineEntry.created_at`.
- [ ] T005 Restrict the private fanout routes to service credentials in
  `NewsFeedSystemDesign/src/main/java/com/example/newsfeedsystemdesign/edge/internal/FanoutInternalSecurityConfig.java`;
  read credentials from runtime configuration.
- [X] T006 Implement typed HTTP clients for `SocialGraphPort`, `UserQueryPort`, and `FeedWritePort` in
  `Fanout Service/src/main/java/com/example/fanout_service/ports/FanoutPortClients.java`; preserve request fields from
  `data-model.md`: `FanoutPostToUser.post_id`, `FanoutPostToUser.recipient_id`, `FanoutPostToUser.created_at`,
  `TimelineEntry.post_id`, and `TimelineEntry.created_at`.

**Checkpoint**: Fanout Service can make typed calls to the documented private
contract without direct cross-service database or cache access. The monolith
does not currently provide those routes.

## Phase 3: User Story 1 - Preserve Feed Distribution (Priority: P1)

**Goal**: Preserve celebrity decisions, recipient eligibility, delivery tasks,
and timeline writes.

**Independent Test**: Feed the extracted fanout service representative posts
with fake port clients; compare eligible recipients, emitted task fields, and
feed-write calls with the monolith baseline.

### Tests for User Story 1

- [X] T007 [P] [US1] Add decision tests for ordinary authors, celebrity authors, and filtered followers in
  `Fanout Service/src/test/java/com/example/fanout_service/application/FanoutApplicationServiceTest.java`.
- [X] T008 [P] [US1] Add request/response contract tests for all three private port clients in
  `Fanout Service/src/test/java/com/example/fanout_service/ports/FanoutPortClientsContractTest.java`.
- [X] T009 [P] [US1] Add delivery-worker tests for recipient mapping and downstream write failures in
  `Fanout Service/src/test/java/com/example/fanout_service/messaging/FanoutPostToUserListenerTest.java`.

### Implementation for User Story 1

- [X] T010 [US1] Implement celebrity checks, follower lookup, and recipient filtering in
  `Fanout Service/src/main/java/com/example/fanout_service/application/FanoutApplicationService.java`; map
  `PostPublished.author_id` and `PostPublished.post_id` as defined in `data-model.md#postpublished`.
- [X] T011 [US1] Create `FanoutPostToUserMessage.java` and the `FanoutTaskPublisher` port with its RabbitMQ
  implementation; preserve `FanoutPostToUser.post_id`, `FanoutPostToUser.recipient_id`, and
  `FanoutPostToUser.created_at` from `data-model.md#fanoutposttouser`.
- [X] T012 [US1] Implement `FanoutPostToUserListener.java` in
  `Fanout Service/src/main/java/com/example/fanout_service/messaging/` to call the feed-write client; map
  `FanoutPostToUser.post_id`, `FanoutPostToUser.recipient_id`, and `FanoutPostToUser.created_at` from
  `data-model.md#fanoutposttouser`.

**Checkpoint**: Unit and private-port contract tests prove the extracted
decision and delivery paths match existing behavior.

## Phase 4: User Story 2 - Preserve Existing System Contracts (Priority: P1)

**Goal**: Send the existing post event to Fanout Service without changing the
public API, event payload, or local notification handling.

**Independent Test**: Publish a `PostPublished` event and verify the RabbitMQ
message matches the existing schema, Notification remains local, and public
feed API contracts remain unchanged.

### Tests for User Story 2

- [ ] T013 [P] [US2] Add a relay contract test for the four required event fields in
  `NewsFeedSystemDesign/src/test/java/com/example/newsfeedsystemdesign/modules/fanout/PostPublishedRabbitRelayTest.java`;
  cite `data-model.md#postpublished` fields `PostPublished.event_id`, `PostPublished.post_id`,
  `PostPublished.author_id`, and `PostPublished.created_at`.
- [ ] T014 [P] [US2] Add a regression test proving the local `PostPublished` event still reaches notification logging in
  `NewsFeedSystemDesign/src/test/java/com/example/newsfeedsystemdesign/modules/notification/NotificationListenerTest.java`.
- [ ] T015 [P] [US2] Add a public contract regression test for `/v1/me/feed` in
  `NewsFeedSystemDesign/src/test/java/com/example/newsfeedsystemdesign/contracts/PublicFeedApiCompatibilityTest.java`;
  verify `NewsFeedSystemDesign/contracts/openapi.yaml` remains unchanged.

### Implementation for User Story 2

- [ ] T016 [US2] Implement `PostPublishedRabbitRelay.java` in
  `NewsFeedSystemDesign/src/main/java/com/example/newsfeedsystemdesign/modules/fanout/` using Spring Modulith's
  persistent event-publication registry and RabbitMQ publisher confirms; serialize `PostPublished.event_id`,
  `PostPublished.post_id`, `PostPublished.author_id`, and `PostPublished.created_at` from `data-model.md#postpublished`.
- [X] T017 [US2] Implement `PostPublishedRabbitListener.java` in
  `Fanout Service/src/main/java/com/example/fanout_service/messaging/` to deserialize the unchanged event and invoke the
  application service; map `PostPublished.event_id`, `PostPublished.post_id`, `PostPublished.author_id`, and
  `PostPublished.created_at` from `data-model.md#postpublished`.

**Checkpoint**: The monolith still publishes the same local event for
Notification, while Fanout Service receives its unchanged RabbitMQ payload.

## Phase 5: User Story 3 - Avoid Duplicate or Lost Deliveries (Priority: P2)

**Goal**: Make broker retries and cutover safe without adding visible duplicate
timeline entries or losing eligible work.

**Independent Test**: Redeliver events and recipient tasks, inject partial
downstream failures, and verify one timeline entry per owner/post and eventual
delivery of every eligible task.

### Tests for User Story 3

- [ ] T018 [P] [US3] Add repeated-append tests to
  `NewsFeedSystemDesign/src/test/java/com/example/newsfeedsystemdesign/modules/feed/FeedWriteServiceTest.java`; verify
  `TimelineEntry.post_id`, `TimelineEntry.created_at`, `CachedTimeline.ownerId`, and `CachedTimeline.entries`
  constraints in `data-model.md#timelineentry-and-cachedtimeline`.
- [ ] T019 [P] [US3] Add RabbitMQ redelivery, partial-handoff, and downstream-retry integration tests in
  `Fanout Service/src/test/java/com/example/fanout_service/messaging/FanoutDeliveryRetryIntegrationTest.java`.

### Implementation for User Story 3

- [ ] T020 [US3] Make repeated `(ownerId, postId)` updates idempotent in
  `NewsFeedSystemDesign/src/main/java/com/example/newsfeedsystemdesign/modules/feed/FeedWritePort.java` while preserving
  atomic sorting and cap behavior; use `TimelineEntry.post_id`, `TimelineEntry.created_at`, `CachedTimeline.ownerId`,
  and `CachedTimeline.entries` from `data-model.md#timelineentry-and-cachedtimeline`.
- [X] T021 [US3] Configure publisher confirms, consumer acknowledgement-after-handoff, and bounded retry behavior in
  `Fanout Service/src/main/java/com/example/fanout_service/config/FanoutRabbitConfiguration.java`.
- [ ] T022 [US3] Remove the local fanout event handlers from
  `NewsFeedSystemDesign/src/main/java/com/example/newsfeedsystemdesign/modules/fanout/FanoutOrchestrator.java` after
  parity and retry tests pass; keep `NotificationListener` active and ensure only Fanout Service consumes fanout work.

**Checkpoint**: Replayed events produce no duplicate timeline entries, transient
failures retry, and the monolith no longer runs fanout after cutover.

## Phase 6: Polish and Cross-Cutting Concerns

**Purpose**: Verify operational signals, regression behavior, and the documented
run path.

- [X] T023 Add structured RabbitMQ delivery/failure logs and a readiness health indicator in `Fanout Service/pom.xml`,
  `Fanout Service/src/main/resources/application.yaml`, and
  `Fanout Service/src/main/java/com/example/fanout_service/health/FanoutReadinessHealthIndicator.java`.
- [ ] T024 Run both Maven test suites and the scenarios in `specs/001-fanout-service-extraction/quickstart.md` with JDK
  25; verify `Fanout Service/pom.xml` and `NewsFeedSystemDesign/pom.xml` remain on the required Java version.

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies. T002 follows T001 because queue setup
  uses its runtime settings.
- **Foundational (Phase 2)**: Depends on Setup. T006 uses the private contracts
  established by T004 and secured by T005.
- **User Stories (Phases 3-5)**: Depend on Foundation. US1 and US2 can proceed
  in parallel after Foundation because their main implementation files are
  separate.
- **US3**: Depends on US1 and US2 being functional; retry and cutover safety
  require both the extracted worker and RabbitMQ event path.
- **Polish (Phase 6)**: Depends on all stories and cutover.

### User Story Dependencies

- **US1 (P1)**: Starts after Foundation; independently testable with fake port
  clients.
- **US2 (P1)**: Starts after Foundation; preserves local notifications and
  bridges the existing event contract to RabbitMQ.
- **US3 (P2)**: Depends on US1 and US2; adds redelivery safety and removes the
  old monolith consumer only after the new path passes tests.

### Within Each User Story

- Write and fail story tests before implementation.
- Implement message models before listeners that consume them.
- Keep the Rabbit event relay and notification listener as separate consumers.
- Remove the legacy fanout handler only after the service path and retry tests
  pass.

### Parallel Opportunities

- T007, T008, and T009 test different service boundaries and can run in parallel.
- T013, T014, and T015 test event relay, local notification, and public API
  compatibility in separate files and can run in parallel.
- US1 and US2 implementation can proceed in parallel after Foundation.
- T018 and T019 cover independent retry boundaries and can run in parallel.

## Parallel Examples

### User Story 1

```text
Task: T007 decision tests in FanoutApplicationServiceTest.java
Task: T008 port contract tests in FanoutPortClientsContractTest.java
Task: T009 worker tests in FanoutPostToUserListenerTest.java
```

### User Story 2

```text
Task: T013 relay contract test in PostPublishedRabbitRelayTest.java
Task: T014 notification regression test in NotificationListenerTest.java
Task: T015 public API compatibility test in PublicFeedApiCompatibilityTest.java
```

### User Story 3

```text
Task: T018 idempotent append tests in FeedWriteServiceTest.java
Task: T019 retry integration tests in FanoutDeliveryRetryIntegrationTest.java
```

## Implementation Strategy

### MVP First (User Story 1)

1. Complete Setup and Foundation.
2. Complete US1 decision, task publishing, and worker implementation.
3. Validate parity with fake ports and the current fanout test cases.
4. Do not cut over production event handling until US2 and US3 pass.

### Incremental Delivery

1. Deliver and verify the fanout decision/worker slice (US1).
2. Add the unchanged RabbitMQ event bridge and local notification regression (US2).
3. Add retry-safe feed writes and cut over from the monolith handler (US3).
4. Run the complete quickstart and both Maven test suites.

## Environment Note

**Scope constraint**: The user prohibited all monolith code changes. Therefore
T004-T005, T013-T016, T018, T020, and T022 remain incomplete. The monolith has
no existing RabbitMQ publisher or private fanout adapters, so T019 broker
integration and T024 end-to-end cutover validation also remain incomplete.
Only service-side tasks are checked; the monolith fanout remains active.

The user's JDK 25 path is `/home/hayashing/.jdks/temurin-25.0.5.1`. RabbitMQ
Compose infrastructure was not available during this implementation run.
