# Tasks: Direct Fanout Data Access

**Input**: Design documents from `specs/002-fanout-direct-data-access/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/`

**Tests**: Required by FR-009. Add focused tests before implementation tasks.

**Organization**: Tasks are grouped by user story. All application and test changes stay inside `Fanout Service/`. Read
the named monolith entities as source references only; do not modify `NewsFeedSystemDesign/`.

## Phase 1: Setup

**Purpose**: Existing Fanout Service project needs no scaffolding changes.

No setup tasks.

## Phase 2: Foundational Gates

**Purpose**: Confirm read-only ownership approval and actual store schemas before service implementation.

- [X] T001 [P] Verify recorded approval for the read-only cross-context exception and scope in
  `specs/002-fanout-direct-data-access/plan.md`
- [X] T002 [P] Inspect configured Neo4j labels, relationship types, direction, properties, and data freshness; reconcile
  contract with read-only source evidence in `specs/002-fanout-direct-data-access/contracts/neo4j-relationship-read.md`
  and `specs/002-fanout-direct-data-access/data-model.md`
- [X] T003 [P] Record the confirmed PostgreSQL `users`, `user_settings`, and collection-table mappings from the Modulith
  JPA entities in `specs/002-fanout-direct-data-access/contracts/postgresql-user-settings-read.md` and
  `specs/002-fanout-direct-data-access/data-model.md`
- [X] T004 [P] Add Spring Data Neo4j, Spring Data JPA, and PostgreSQL JDBC driver dependency in
  `News-Feed-Fanout-Service/pom.xml`
- [X] T005 [P] Add runtime Neo4j and PostgreSQL properties and disable schema generation in
  `News-Feed-Fanout-Service/src/main/resources/application.yaml`

**Checkpoint**: T002 and T003 need access to the configured stores. Do not invent schema evidence or alter either
database. Complete T001-T005 before story work.

## Phase 2.5: Delivery Queue Publisher Boundary

**Purpose**: Ensure Fanout Service publishes delivery messages but never consumes the delivery queue. Keep
`PostPublishedRabbitListener` as the input-event consumer; a worker in the separate fanout-worker repository owns
delivery-queue consumption and feed writes.

- [X] T006 [P] Update `specs/002-fanout-direct-data-access/spec.md`, `plan.md`, `data-model.md`, `research.md`,
  `contracts/fanout-decision.md`, and `quickstart.md` to define Fanout Service as a delivery-queue producer only and the
  external worker as delivery consumer/feed writer
- [X] T007 [P] Add publisher-boundary tests in
  `News-Feed-Fanout-Service/src/test/java/com/example/fanout_service/messaging/FanoutDeliveryPublisherBoundaryTest.java`
  proving per-recipient delivery messages are published, `PostPublishedRabbitListener` remains the input consumer, and
  Fanout Service does not consume the delivery queue or call the feed-write HTTP endpoint
- [X] T008 Remove delivery-queue consumption and feed-write HTTP handling from
  `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/messaging/FanoutPostToUserListener.java`,
  `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/ports/FeedWritePort.java`, and
  `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/ports/FanoutPortClients.java`; remove obsolete
  tests and runtime properties while retaining `PostPublishedRabbitListener` and `RabbitFanoutTaskPublisher`

**Checkpoint**: Fanout Service consumes published-post events and publishes recipient delivery messages. It has no
listener for the delivery queue and performs no feed writes.

## Phase 3: User Story 1 - Resolve Relationships Directly (Priority: P1)

**Goal**: Read follower relationships from Neo4j and preserve the celebrity threshold and follower selection behavior.

**Independent Test**: For ordinary, threshold-edge, celebrity, empty, and failed graph reads, verify count decisions,
follower IDs, no follower-ID query for celebrities, and propagated failures.

### Tests for User Story 1

- [X] T009 [US1] Add Neo4j adapter tests for incoming follower direction, threshold behavior, skipped follower lookup
  for celebrities, empty followers, and query failures in
  `News-Feed-Fanout-Service/src/test/java/com/example/fanout_service/graph/Neo4jSocialGraphReaderTest.java`

### Implementation for User Story 1

- [X] T010 [P] [US1] Add a service-owned Neo4j relationship read model and parameterized read adapter in
  `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/graph/RelationshipReadModel.java` and
  `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/graph/Neo4jSocialGraphReader.java`; derive
  follower/followee mapping from
  `NewsFeedSystemDesign/src/main/java/com/example/newsfeedsystemdesign/modules/socialgraph/RelationshipEntity.java`,
  follow the Neo4j contract, and map `User.id` as defined in `data-model.md`
- [X] T011 [P] [US1] Remove only the Social Graph HTTP implementation from
  `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/ports/FanoutPortClients.java`, retaining the
  feed-write adapter

**Checkpoint**: Neo4j reader preserves the existing `count >= threshold` decision, does not fetch follower IDs for
celebrities, and propagates query errors.

## Phase 4: User Story 2 - Filter Recipients From User Data (Priority: P1)

**Goal**: Read PostgreSQL user and settings data directly and preserve mute, block, private-visibility, and
missing-settings behavior.

**Independent Test**: For eligible, muted, blocked, private, and missing-settings recipients, compare returned IDs with
current rules; verify bounded reads and propagated database errors.

### Tests for User Story 2

- [X] T012 [US2] Add PostgreSQL reader tests for user/settings mapping, mute/block/private filtering, missing settings,
  bounded batches, and failed reads in
  `News-Feed-Fanout-Service/src/test/java/com/example/fanout_service/identity/PostgreSqlUserSettingsReaderTest.java`

### Implementation for User Story 2

- [X] T013 [P] [US2] Add service-owned PostgreSQL read models for `UserEntity` and `UserSettingsEntity`, and
  repositories in `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/identity/UserReadModel.java`,
  `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/identity/UserRepository.java`,
  `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/identity/UserSettingsReadModel.java`, and
  `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/identity/UserSettingsRepository.java`; derive
  fields from `NewsFeedSystemDesign/src/main/java/com/example/newsfeedsystemdesign/modules/identity/UserEntity.java` and
  `NewsFeedSystemDesign/src/main/java/com/example/newsfeedsystemdesign/modules/identity/UserSettingsEntity.java`; map
  `UserSettings.user_id`, `UserSettings.muted_user_ids`, `UserSettings.blocked_user_ids`, and `UserSettings.visibility`
  per `data-model.md` and T003 physical evidence
- [X] T014 [US2] Implement bounded-batch PostgreSQL recipient filtering in
  `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/identity/PostgreSqlUserSettingsReader.java`; allow
  recipients with no settings row and propagate incomplete or failed reads
- [X] T015 [P] [US2] Remove only the user-settings HTTP implementation from
  `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/ports/FanoutPortClients.java`, retaining the
  feed-write adapter

**Checkpoint**: PostgreSQL reads preserve existing eligibility behavior. Missing rows remain eligible; database errors
never become empty success results.

## Phase 5: User Story 3 - Preserve Existing Fanout Outcomes (Priority: P2)

**Goal**: Preserve event and delivery outcomes while integrating both direct readers and publishing unchanged delivery
messages for the external worker.

**Independent Test**: Process representative events against seeded stores and compare recipient IDs and delivery fields;
inject either store failure and verify no successful partial fanout result. Confirm no relationship/settings/feed-write
HTTP requests or store writes; verify only the external worker consumes delivery messages.

### Tests for User Story 3

- [ ] T016 [US3] Add integration and parity coverage for ordinary authors, celebrities, filtered and missing-settings
  recipients, store failures, unchanged delivery fields, read-only behavior, and no relationship/settings/feed-write
  HTTP requests in
  `News-Feed-Fanout-Service/src/test/java/com/example/fanout_service/integration/DirectDataAccessIntegrationTest.java`

### Implementation for User Story 3

- [X] T017 [US3] Scope Spring Data Neo4j and JPA repository/entity scanning to the service-owned graph and identity read
  models in `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/FanoutServiceApplication.java`,
  preserving the existing fanout port interfaces

**Checkpoint**: Combined parity and failure tests pass. Event, notification, and delivery payload behavior stays
unchanged; the external worker owns feed writes.

## Phase 6: Polish and Cross-Cutting Concerns

**Purpose**: Expose direct-store readiness and document runnable validation.

- [X] T018 Include Neo4j and PostgreSQL availability in readiness reporting and cover it in
  `News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/health/FanoutReadinessHealthIndicator.java`,
  `News-Feed-Fanout-Service/src/test/java/com/example/fanout_service/health/FanoutReadinessHealthIndicatorTest.java`,
  and `News-Feed-Fanout-Service/src/main/resources/application.yaml`
- [X] T019 Update runnable prerequisites and expected validation outcomes in
  `specs/002-fanout-direct-data-access/quickstart.md`, including the external delivery-queue consumer and feed-write
  boundary

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: Existing project; no setup work.
- **Foundational (Phase 2)**: T001-T003 can run in parallel. T004-T005 can run after schema and approval gates; they
  touch separate files.
- **Delivery queue boundary (Phase 2.5)**: Depends on Phase 2 and blocks story implementation. T006 and T007 can run in
  parallel; T008 follows both.
- **US1 (Phase 3)**: Depends on Phase 2.5. T009 precedes T010-T011. T010 and T011 touch separate files and can run in
  parallel.
- **US2 (Phase 4)**: Depends on Phase 2.5 and US1 integration. T012 precedes T013-T015. T013 and T015 can run in
  parallel; T014 depends on T013.
- **US3 (Phase 5)**: Depends on US1 and US2. T016 establishes combined acceptance coverage; T017 completes integration.
- **Polish (Phase 6)**: Depends on all desired stories.

### User Story Dependencies

- **US1 (P1)**: Starts after Phase 2.5; independent of US2.
- **US2 (P1)**: Depends on US1 because both supply direct readers to the same application flow.
- **US3 (P2)**: Depends on US1 and US2.

### Parallel Opportunities

- T001-T003 are independent approval and source-schema checks.
- T004 and T005 use separate files after foundational gates pass.
- T006 documentation alignment and T007 publisher-boundary test use separate files and can run in parallel; T008 follows
  both.
- T010 and T011 use separate files after T009.
- T013 and T015 use separate files after T012; T014 follows T013.

## Parallel Examples

```text
Phase 2 after access is available:
Task: T001 approval record check in specs/002-fanout-direct-data-access/plan.md
Task: T002 Neo4j schema verification in specs/002-fanout-direct-data-access/contracts/neo4j-relationship-read.md
Task: T003 PostgreSQL schema verification in specs/002-fanout-direct-data-access/contracts/postgresql-user-settings-read.md

Phase 2.5 after Phase 2:
Task: T006 Align feature documents with the delivery-queue ownership boundary
Task: T007 Add publisher-only and no-consumer tests

US1 after Phase 2.5 and T009:
Task: T010 Neo4j read model and adapter in News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/graph/
Task: T011 Social Graph HTTP removal in News-Feed-Fanout-Service/src/main/java/com/example/fanout_service/ports/FanoutPortClients.java
```

## Implementation Strategy

### MVP First

1. Complete Phase 2. Stop if store schemas or read-only ownership cannot be verified.
2. Complete Phase 2.5. Confirm Fanout Service publishes delivery messages but does not consume them.
3. Complete US1 to deliver Neo4j relationship reads and celebrity decisions.
4. Complete US2 to deliver PostgreSQL user/settings reads and recipient filtering.
5. Complete US3 to verify combined parity, failures, and unchanged delivery behavior.

### Incremental Delivery

1. Deliver and verify the Neo4j reader.
2. Deliver and verify the PostgreSQL user/settings reader.
3. Integrate both readers and verify fanout outcomes.
4. Verify readiness and quickstart scenarios.

## Notes

- Every code change stays in `Fanout Service/`; do not modify `NewsFeedSystemDesign/` source, schema, configuration, or
  contracts.
- `RelationshipEntity` is a mapping reference. Map its follower/followee meaning to the verified Neo4j graph; do not
  assume the SQL row ID or timestamp exists in Neo4j without T002 evidence.
- `UserEntity` is a mapping reference for the service-owned PostgreSQL read model. `UserSettingsEntity` semantics are
  canonical for recipient eligibility.
- Use read-only credentials. Do not add DDL, migrations, synchronization, or writes to either source.
- Keep `PostPublished` and `FanoutPostToUser` payload contracts unchanged. Retain the `PostPublished` input listener;
  only the external fanout worker consumes delivery messages and writes feeds.
