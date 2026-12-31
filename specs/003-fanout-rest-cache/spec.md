# Feature Specification: Fanout REST Ingress and Cache-Aside Reads

**Feature Branch**: `[003-fanout-rest-cache]`

**Created**: 2026-12-26

**Status**: Draft

**Input**: User description: "I want to implement 2 things: firstly, this service is directly behind a load balancer, so
it should handle redirected request from load balancer by exposing out Rest Endpoint. The final one is when fanout reach
out to read user and user-settings, it should read from cache using cache-aside strategy"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Hand Off Published Posts to Fanout (Priority: P1)

A user submits a post through the Load Balancer to Post Service. Post Service creates the post and returns the public
post-created status. After a successful creation, Post Service sends the resulting post-published event to Fanout
through its REST endpoint. Fanout processes the event and publishes delivery work using the existing delivery contract.

**Why this priority**: Fanout needs a service endpoint for the Post Service handoff while post creation remains owned by
Post Service.

**Independent Test**: Submit a valid `CreatePostRequest` to Post Service through the Load Balancer, verify the existing
post-created response, then verify Post Service's `PostPublished` handoff triggers the established fanout and delivery
outcomes.

**Acceptance Scenarios**:

1. **Given** a valid `CreatePostRequest`, **When** the Load Balancer routes it to Post Service, **Then** Post Service
   creates the post and returns the existing post-created response.
2. **Given** Post Service successfully created a post, **When** it sends the matching `PostPublished` event to Fanout's
   REST endpoint, **Then** Fanout runs the existing fanout decision and publishes the expected delivery messages.
3. **Given** post creation fails, **When** Post Service handles the request, **Then** it returns a failure and does not
   send a `PostPublished` handoff to Fanout.
4. **Given** Fanout receives an invalid `PostPublished` payload, **When** it validates the request, **Then** it rejects
   the request and publishes no delivery messages.
5. **Given** Fanout cannot complete a required store read or delivery publication, **When** it handles the handoff,
   **Then** it returns a failure outcome so Post Service's handoff retry policy can retry it.

---

### User Story 2 - Reuse Cached User and Settings Reads (Priority: P1)

During fanout, the service reuses cached user and user-settings data when available and loads missing data from the
authoritative PostgreSQL source, preserving existing recipient eligibility behavior.

**Why this priority**: Repeated recipient lookups should reduce direct database work while preserving correct delivery
decisions.

**Independent Test**: Exercise cache hits, misses, missing settings, cache failures, and PostgreSQL failures; verify
database access and recipient outcomes for each case.

**Acceptance Scenarios**:

1. **Given** user or settings data is present in cache, **When** fanout reads it, **Then** the cached data is used
   without a PostgreSQL read for that data.
2. **Given** user or settings data is absent from cache, **When** fanout reads it and PostgreSQL succeeds, **Then** the
   service returns the database value and stores it in cache for subsequent reads.
3. **Given** a recipient has no settings row in PostgreSQL, **When** fanout reads the recipient settings, **Then** the
   existing missing-settings eligibility behavior is preserved and the absence can be cached.
4. **Given** the cache is unavailable, **When** fanout reads user or settings data, **Then** the service continues
   through PostgreSQL when possible and does not treat a cache error as missing data.
5. **Given** cache misses and PostgreSQL is unavailable, **When** fanout needs the data, **Then** processing fails
   rather than treating unavailable data as an empty or default result.

---

### Edge Cases

- A cache entry is absent or malformed.
- A cache write fails after PostgreSQL returned a valid value.
- Settings data is absent from PostgreSQL.
- The Load Balancer or Post Service retries a handoff after a timeout that occurred after delivery publication.
- The cache service is unavailable while PostgreSQL remains available, or vice versa.
- The RabbitMQ input and REST handoff receive the same event.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The public post-creation request MUST continue to be routed by the Load Balancer to Post Service. Fanout
  Service MUST NOT create posts or take ownership of post persistence.
- **FR-002**: Post Service MUST continue to accept the existing `CreatePostRequest` contract and return the existing
  post-created response after successful post creation.
- **FR-003**: After successful post creation, Post Service MUST send a `PostPublished` event containing `event_id`,
  `post_id`, `author_id`, and `created_at` to a versioned REST endpoint on Fanout Service.
- **FR-004**: Fanout MUST validate the complete `PostPublished` payload, run the existing fanout flow, and publish
  unchanged delivery messages on success.
- **FR-005**: Fanout MUST report a failed handoff when required store reads or delivery publication fail. Post Service
  MUST retry failed handoffs without reporting post creation as failed after the post has already been created.
- **FR-006**: Fanout's REST endpoint MUST be reachable through the trusted service/API edge, and authentication and rate
  limiting MUST remain at that stateless edge.
- **FR-007**: The existing RabbitMQ post-published input path MUST remain supported. A given `PostPublished` event MUST
  be submitted through only one input path to avoid duplicate fanout work.
- **FR-008**: The repository root MUST contain a copy of `News-Feed-System-Modulith/contracts/openapi.yaml` at
  `contracts/openapi.yaml`; the root copy MUST retain and stay synchronized with the existing `CreatePostRequest`,
  post-created response, and shared entity schemas.
- **FR-009**: Fanout MUST use cache-aside reads for user and user-settings data: use a cached value when present,
  otherwise read PostgreSQL and populate the cache after a successful read.
- **FR-010**: Fanout MUST preserve existing recipient eligibility rules for muted authors, blocked authors, private
  recipients, and recipients without settings rows on cache hits and cache misses.
- **FR-011**: Cache failures MUST NOT be interpreted as missing user/settings data. When cache access fails, Fanout MUST
  use PostgreSQL if available.
- **FR-012**: PostgreSQL failures after a cache miss MUST fail fanout processing; unavailable source data MUST NOT be
  converted into an empty or default-eligible result.
- **FR-013**: User and user-settings source data MUST be treated as unchanged during this feature. Cache invalidation
  and source-data mutation handling are out of scope.

### Key Entities

- **CreatePostRequest**: Public post input containing required content and optional media URLs; handled by Post Service.
- **CreatePostResponse**: Post Service's response containing the created post ID and creation time.
- **PostPublished**: Post Service handoff to Fanout containing event ID, post ID, author ID, and creation time.
- **User profile**: User identity and profile fields read from PostgreSQL for fanout processing.
- **User settings**: Recipient mute list, block list, visibility, and settings-row existence that determine delivery
  eligibility.
- **Cached read entry**: Cached user profile or settings data derived from PostgreSQL.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Every successfully created post produces a `PostPublished` handoff to Fanout, and every accepted handoff
  produces the same eligible-recipient decisions and delivery payloads as the established fanout flow.
- **SC-002**: Invalid `PostPublished` requests produce zero delivery messages.
- **SC-003**: Every cache hit avoids the corresponding PostgreSQL read; every cache miss with an available database
  returns and caches the database result.
- **SC-004**: Cache outages do not prevent fanout while PostgreSQL is available, and PostgreSQL failures on cache misses
  never produce a successful partial fanout result.
- **SC-005**: Repeated user/settings reads use cached data while the source data remains unchanged.

## Assumptions

- The Load Balancer authenticates and rate-limits public post-creation requests before routing them to Post Service.
- Post Service owns post creation and remains responsible for the `CreatePostRequest`/post-created response contract.
- Post Service calls Fanout's REST endpoint with `PostPublished` only after successful post creation; Fanout does not
  call the Modulith.
- The root OpenAPI contract copy is kept synchronized with the Modulith contract during contract changes.
- PostgreSQL remains authoritative for user and user-settings data; cache entries are derived and may be discarded.
- User and user-settings data will not change during this feature, so cache invalidation is not required.
- Existing fanout eligibility and delivery-message contracts remain unchanged.
- The cache is shared consistently across Fanout Service instances behind the Load Balancer.