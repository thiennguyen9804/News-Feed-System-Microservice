# Feature Specification: Fanout Service Extraction

**Feature Branch**: `not-created`

**Created**: 2026-12-25

**Status**: Draft

**Input**: User description: "I want to extract fanout of monolith to a separate, existed service name Fanout Service using java 25 + spring boot 4, migrate the code only, ensure no side effect"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Preserve Feed Distribution (Priority: P1)

As a user who publishes a post, I want the existing fanout behavior to continue
after its code moves to Fanout Service, so eligible followers receive the same
feed entries and ineligible followers receive none.

**Why this priority**: Feed distribution is the core behavior being migrated.

**Independent Test**: Run the same post and follower scenarios against the current
and extracted implementations, then compare recipients, queued work, and feed
timeline writes.

**Acceptance Scenarios**:

1. **Given** a post from an ordinary account, **When** fanout processes it,
   **Then** the same eligible followers receive the same timeline entries as
   before extraction.
2. **Given** a post from an account above the existing celebrity threshold,
   **When** fanout processes it, **Then** it skips push fanout and preserves the
   existing pull-on-read behavior.
3. **Given** a follower is muted, blocked, or restricted by existing preferences,
   **When** fanout processes a post, **Then** that follower receives no push
   delivery for the post.

### User Story 2 - Preserve Existing System Contracts (Priority: P1)

As a maintainer, I want the extraction to preserve existing event and feed-write
contracts, so other modules continue operating without changes to their behavior.

**Why this priority**: Unchanged contracts limit migration risk and unintended
effects outside fanout.

**Independent Test**: Run existing contract and integration tests, plus a
before-and-after comparison of event consumption and feed-write requests.

**Acceptance Scenarios**:

1. **Given** a valid `PostPublished` event, **When** Fanout Service processes it,
   **Then** it consumes the existing event shape and emits the same fanout tasks
   as the current implementation.
2. **Given** a fanout task is processed, **When** its recipient timeline is
   updated, **Then** the existing `FeedWritePort` contract and timeline cap
   behavior remain unchanged.
3. **Given** clients use existing post and feed flows, **When** the extraction is
   complete, **Then** their APIs and observable behavior remain unchanged.

### User Story 3 - Avoid Duplicate or Lost Deliveries (Priority: P2)

As a maintainer, I want retries and migration cutover to avoid duplicate or lost
feed deliveries, so transient failures do not create new user-visible effects.

**Why this priority**: Moving asynchronous processing can introduce duplicate or
missing work if both old and new consumers run or if retries are not safe.

**Independent Test**: Replay and retry representative events across the cutover
and verify intended timeline updates occur once, with no missing eligible
recipients.

**Acceptance Scenarios**:

1. **Given** one event is retried, **When** processing completes, **Then** it
   causes no duplicate user-visible timeline entry.
2. **Given** cutover is in progress, **When** an event is handled, **Then** only
   one active fanout implementation produces its deliveries.
3. **Given** a downstream feed write fails transiently, **When** existing retry
   behavior resumes processing, **Then** eligible work is not silently lost.

### Edge Cases

- An event is delivered more than once or retried after partial processing.
- A follower list or preference lookup is empty, unavailable, or partially fails.
- A follower crosses the existing celebrity threshold near event processing time.
- A feed write fails after some recipient tasks have already succeeded.
- Both the old consumer and Fanout Service are accidentally active during cutover.
- Fanout Service is unavailable while an event is waiting for processing.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The fanout responsibility MUST be moved from the monolith into the
  existing Fanout Service; the work MUST NOT create another service.
- **FR-002**: The migration MUST preserve current fanout decisions, including
  celebrity push-versus-pull behavior and the existing threshold.
- **FR-003**: The migration MUST preserve follower lookup, preference filtering,
  task creation, feed writes, and timeline-cap behavior.
- **FR-004**: Fanout Service MUST consume the existing `PostPublished` event
  contract and use the existing `FeedWritePort` contract. Their payloads and
  externally observable semantics MUST NOT change as part of this work.
- **FR-005**: The monolith MUST stop executing the extracted fanout behavior
  after cutover. Each event MUST be handled by only one active fanout
  implementation.
- **FR-006**: Retries and cutover MUST NOT introduce duplicate or lost
  user-visible feed deliveries compared with the existing behavior.
- **FR-007**: The extraction MUST NOT change post publishing, notification,
  feed retrieval, public APIs, data ownership, cache semantics, or other
  non-fanout behavior.
- **FR-008**: Changes MUST be limited to code needed to move and connect fanout
  to the existing Fanout Service. New infrastructure, new services, unrelated
  refactoring, and changes to non-fanout behavior or data contracts are out of
  scope.
- **FR-009**: Automated tests MUST compare existing and extracted fanout outcomes
  for ordinary accounts, celebrity accounts, filtered recipients, retries, and
  downstream failures.

### Key Entities *(include if feature involves data)*

- **PostPublished**: Existing event describing a published post and its author.
- **Fanout task**: Existing unit of queued work identifying a post and recipient.
- **Timeline entry**: Existing feed item reference containing a post identifier
  and creation time.
- **Fanout outcome**: The recipients, queued work, and feed writes produced for
  a published post.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: For every characterized test scenario, the extracted implementation
  produces the same eligible recipient set, task payloads, and timeline writes
  as the current implementation.
- **SC-002**: All existing post publishing, notification, and feed retrieval
  regression tests pass without changes to their expected behavior.
- **SC-003**: Across retry and cutover tests, zero eligible deliveries are lost
  and zero additional duplicate timeline entries are produced.
- **SC-004**: No public API, event payload, or feed-write contract changes are
  required to complete the extraction.
- **SC-005**: The existing Fanout Service owns fanout processing after cutover;
  no fanout consumer remains active in the monolith.

## Assumptions

- “No side effect” means no unintended or unrelated behavior changes. Intended
  fanout effects—enqueueing recipient work and writing eligible feed timelines—
  continue as before.
- The existing Fanout Service is the target and can adopt the current event and
  feed-write contracts without changing those contracts.
- Existing infrastructure and deployment mechanisms already support Fanout
  Service; this work reuses them and does not add or change them.
- The current monolith implementation and its tests define behavior wherever
  this specification says “existing” or “current.”
- The implementation uses the user-mandated Java 25 and Spring Boot 4 stack.
- This specification uses `NewsFeedSystemDesign/docs/ARCHITECTURE.md` as the
  architecture reference. Source-code details remain to be verified during
  planning; no graph currently exists for code-level graph queries.
