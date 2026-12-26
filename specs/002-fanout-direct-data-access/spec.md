# Feature Specification: Direct Fanout Data Access

**Feature Branch**: `not-created`

**Created**: 2026-12-25

**Status**: Draft

**Input**: User description: "I want the fanout service connect to neo4j to get relationship and query postgresql for user data, not request to another service"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Resolve Relationships Directly (Priority: P1)

As a user who publishes a post, I want Fanout Service to read the author's
celebrity status and followers from relationship data directly, so fanout does
not depend on another service for those lookups.

**Why this priority**: Relationship lookup determines whether push fanout runs
and which recipients can receive a post.

**Independent Test**: Seed representative relationship data and process the
same post scenarios through the current and direct-read behavior. Compare the
celebrity decision, recipient IDs, and generated delivery work.

**Acceptance Scenarios**:

1. **Given** an ordinary author with followers, **When** Fanout Service handles
   the post event, **Then** it reads those followers and applies the existing
   push-fanout decision.
2. **Given** an author at or above the configured celebrity threshold, **When**
   Fanout Service handles the event, **Then** it creates no push-delivery work.
3. **Given** relationship data is unavailable, **When** Fanout Service handles
   the event, **Then** it reports a retryable failure and creates no partial
   delivery work.

---

### User Story 2 - Filter Recipients From User Data (Priority: P1)

As a user, I want recipient preferences to be read directly from user data, so
muted, blocked, or private recipients keep the same existing protection without
requiring a separate service request.

**Why this priority**: Incorrect preference filtering can expose posts to
recipients who should not receive them.

**Independent Test**: Seed user settings for eligible and ineligible recipients,
process the same event, and compare the resulting recipient set with the
existing behavior.

**Acceptance Scenarios**:

1. **Given** followers with ordinary, muted, blocked, and private settings,
   **When** Fanout Service evaluates recipients, **Then** it creates delivery
   work only for recipients allowed by existing rules.
2. **Given** user data cannot be read, **When** Fanout Service evaluates
   recipients, **Then** it fails visibly and does not treat the recipients as
   eligible by default.

---

### User Story 3 - Preserve Existing Fanout Outcomes (Priority: P2)

As a maintainer, I want direct data reads to preserve current fanout outcomes,
so changing where data is read does not change post distribution.

**Why this priority**: A data-access change must not alter public behavior or
unrelated notification and feed flows.

**Independent Test**: Run characterization cases for ordinary authors,
celebrities, empty follower lists, and filtered recipients; compare eligible
recipient IDs and delivery payloads.

**Acceptance Scenarios**:

1. **Given** matching relationship and user data in the direct-read sources,
   **When** the same event is processed, **Then** the eligible recipient set and
   delivery payloads match the existing fanout behavior.
2. **Given** Fanout Service reads relationship or user data, **When** those
   reads complete, **Then** it has not written or changed either data source.

### Edge Cases

- The author has no followers or the relationship query returns no records.
- A user has no preference row; preserve the existing default eligibility.
- A relationship or settings query returns incomplete data or fails mid-read.
- Neo4j and PostgreSQL contain inconsistent or stale data.
- A celebrity threshold changes while a post event is being processed.
- A post event is redelivered after a partial fanout attempt.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: For fanout decisions, Fanout Service MUST obtain relationship and
  follower information directly from Neo4j, without making a request to another
  service for those reads.
- **FR-002**: Fanout Service MUST obtain recipient settings directly from
  PostgreSQL, without making a request to another service for those reads.
- **FR-003**: Relationship reads MUST preserve the existing celebrity threshold
  and follower-selection behavior.
- **FR-004**: User-setting reads MUST preserve existing mute, block, and
  `private`-visibility filtering. A missing preference record MUST retain the
  existing default eligibility behavior.
- **FR-005**: Fanout Service MUST preserve the existing `PostPublished` input,
  delivery-task fields, and recipient outcomes.
- **FR-006**: Database read failures MUST be surfaced as processing failures;
  the service MUST NOT substitute empty followers, eligible recipients, or
  successful processing when a required read fails.
- **FR-007**: This feature MUST use read-only access to Neo4j and PostgreSQL and MUST
  NOT change data in either source.
- **FR-008**: The feature MUST NOT change public APIs, local notifications,
  timeline cache semantics, or event payloads. Fanout Service MUST NOT perform
  feed writes.
- **FR-009**: Automated tests MUST compare direct-read outcomes with the
  established behavior for ordinary authors, celebrities, and filtered
  recipients.
- **FR-010**: Direct access to data owned by other bounded contexts is an
  explicit exception to Constitution Principle IV and MUST receive documented
  architecture approval before implementation.
- **FR-011**: Fanout Service MUST consume published-post events and publish
  per-recipient delivery messages only. It MUST NOT consume the delivery queue
  or call a feed-write endpoint. The separate fanout worker owns delivery-queue
  consumption and feed writes.

### Key Entities *(include if data involved)*

- **Relationship**: A follower-to-author connection and the follower count used
  for the existing celebrity decision.
- **User preference**: The recipient's mute, block, and visibility settings
  used to determine eligibility.
- **Post event**: The existing event identifying a published post, its author,
  and creation time.
- **Fanout delivery**: A post and eligible recipient pair produced for
  downstream feed delivery.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Direct reads produce the same eligible recipient set and delivery
  fields as the established implementation in 100% of characterized test cases.
- **SC-002**: Relationship and recipient-preference evaluation requires zero
  requests to another service.
- **SC-003**: In 100% of injected required-data failures, the event is reported
  as failed and no success-shaped fanout result is produced.
- **SC-004**: Existing public API, notification, and feed regression tests show
  zero behavior changes.

## Assumptions

- Neo4j contains current relationship and follower-count data, and PostgreSQL
  contains user settings matching the existing fanout rules. Data ingestion and
  synchronization into those stores are outside this feature.
- Fanout Service receives the existing `PostPublished` event and publishes the
  existing delivery messages. A separate fanout worker consumes those messages
  and owns feed writes; this service does not call a feed-write endpoint.
- Fanout Service receives separate read-only credentials for Neo4j and PostgreSQL.
  Credentials are supplied at runtime and are not stored in source control.
- The user explicitly selected Neo4j and PostgreSQL for these reads. This creates a
  cross-context data-access exception to Constitution Principle IV; reviewers
  must approve the exception before implementation.
- Existing fanout code and tests define threshold, filtering, and delivery
  behavior.
