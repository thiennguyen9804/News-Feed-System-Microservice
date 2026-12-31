# Implementation Plan: Direct Fanout Data Access

**Branch**: `002-fanout-direct-data-access` | **Date**: 2026-12-25 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/002-fanout-direct-data-access/spec.md`

## Summary

Change Fanout Service's relationship and recipient-preference reads to Neo4j
and PostgreSQL, and make its RabbitMQ boundary producer-only for per-recipient
delivery messages. A separate fanout worker consumes delivery messages and
performs feed writes. Keep existing fanout rules and RabbitMQ payloads. No
monolith code or schema changes are included.

Repository inspection found the monolith currently maps relationships and user
settings through JPA; no Neo4j relationship model or synchronization path exists
in source. This plan therefore assumes Neo4j is already populated and current.
The PostgreSQL source must contain current user/settings data before cutover. Migration and ongoing writer ownership are
external prerequisites; Fanout Service does not copy or synchronize this data.
Neo4j graph contract is defined in this feature's contracts and must be
verified against the supplied data before implementation.

## Technical Context

**Language/Version**: Java 25.

**Primary Dependencies**: Spring Boot 4.2.1; Spring Data Neo4j; Spring Data JPA;
PostgreSQL JDBC driver; existing Spring AMQP/RabbitMQ and Actuator dependencies.

**Storage**: Read Neo4j relationship nodes/edges and PostgreSQL `user_settings` data.
Both connections use read-only service credentials. Fanout Service does not
write to either store. Redis is not used for these reads.

**Testing**: Existing Maven/JUnit 5 suite; unit tests for decision and mapping
behavior, plus integration tests against the user's Compose-provided Neo4j,
PostgreSQL, and RabbitMQ.

**Target Platform**: Existing Java service runtime and user-provided Compose
environment.

**Project Type**: Change to the existing `Fanout Service` web service.

**Performance Goals**: No new latency or throughput SLO was provided. Avoid
per-recipient service calls; use bounded batch reads for recipient settings and
avoid loading follower IDs when the author is a celebrity.

**Constraints**: Do not modify `NewsFeedSystemDesign` code, schemas, or public
contracts. Relationship and preference reads must access their data stores
directly. Keep existing event and delivery fields. Fanout Service consumes
`PostPublished` and publishes delivery messages; it does not consume delivery
messages or perform feed writes. Use read-only DB accounts; do not add writes,
migrations, or data synchronization in this feature. Direct cross-context
reads are a documented Constitution Principle IV exception.

**Scale/Scope**: Only fanout's follower/celebrity and recipient-eligibility
lookups. Post publishing, notifications, timeline writes, and feed retrieval
remain outside this feature.

## Constitution Check

*GATE: Re-check after Phase 1 design. The direct-read exception must be recorded
and approved before implementation.*

- **I. Domain-Aligned Modularity**: Exception required. Fanout Service will read
  data owned by Social Graph and Identity. Mitigation: read-only DB credentials,
  private service-side read models, no cross-context writes or imported
  monolith entities.
- **II. Modular Monolith Before Service Extraction**: Existing Fanout Service
  remains the target. This plan adds no service and changes no monolith code.
- **III. Deliberate Polyglot Technology**: Pass. Keep the existing Java 25 /
  Spring Boot 4.2.1 service stack.
- **IV. Explicit Contracts and Data Ownership**: Exception required. Direct
  database reads conflict with the owning-module contract rule. The user
  explicitly requested this access pattern; rationale and read boundaries are
  documented here and in `research.md`. Record the architecture exception in
  implementation review. The owning contexts remain the only writers.
- **V. Verifiable Quality and Operations**: Pass with tests for parity,
  missing settings, connection failures, retry behavior, and readiness for
  RabbitMQ, Neo4j, and PostgreSQL.

**Gate status**: The user-mandated exception is justified and documented.
Implementation review must record it and confirm that Neo4j has the schema and
current relationship data described by the contract.

**Approval record**: The feature requester explicitly approved the scoped,
read-only cross-context access exception in conversation on 2026-12-25. Scope:
Fanout Service reads relationships from Neo4j and recipient settings from
PostgreSQL. No cross-context writes, DDL, data synchronization, or monolith edits
are approved.

## Project Structure

### Documentation (this feature)

```text
specs/002-fanout-direct-data-access/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
└── contracts/
    ├── neo4j-relationship-read.md
    ├── postgresql-user-settings-read.md
    └── fanout-decision.md
```

### Source Code

```text
News-Feed-Fanout-Service/
├── pom.xml
├── src/main/resources/application.yaml
├── src/main/java/com/example/fanout_service/
│   ├── application/             # Existing fanout decision logic
│   ├── graph/                   # Read-only Neo4j relationship adapter
│   ├── identity/                # Read-only PostgreSQL user-settings model/repository
│   ├── messaging/               # Existing RabbitMQ event and delivery adapters
│   ├── ports/                   # Remove graph/user/feed-write HTTP clients
│   └── health/                  # Dependency readiness
└── src/test/java/com/example/fanout_service/
    ├── application/
    ├── graph/
    ├── identity/
    └── messaging/
```

`NewsFeedSystemDesign/` is intentionally absent from the source-change scope.
The monolith's existing `relationships` PostgreSQL table does not populate Neo4j by
itself. Neo4j data ownership and synchronization are external prerequisites,
not work in this feature. Fanout Service publishes recipient delivery messages
only. The separate fanout-worker repository owns delivery-queue consumption and
feed writes.

**Structure Decision**: Keep all implementation changes within the existing
Fanout Service. Use a Neo4j adapter for relationship reads and a separate JPA
read model/repository for `user_settings`; do not share monolith entity classes.

## Post-Design Constitution Check

- **Domain/data ownership**: Direct reads remain an explicit, user-requested
  exception. Neo4j and PostgreSQL accounts are read-only; no store writes, DDL, or
  monolith edits are planned. Record the exception in implementation review.
- **Compatibility**: Event and delivery payloads and notification handling
  remain unchanged. Fanout Service does not perform feed writes; the separate
  fanout worker owns that boundary.
- **Reliability**: Either database failing is a failed event read, not an empty
  success. RabbitMQ retry/DLQ behavior handles failures. The two stores do not
  provide a shared snapshot; parity assumes their data is current.
- **Gate**: Pass with the documented exception. Verify Neo4j schema and data
  freshness before implementation and runtime cutover.

## Complexity Tracking

| Violation                                                                         | Why Needed                                                                                                                                                        | Simpler Alternative Rejected Because                                                                                                                   |
|-----------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------|
| Direct read-only access to Social Graph and Identity data (Constitution I and IV) | User explicitly requires Fanout Service to query Neo4j and PostgreSQL without service calls for these reads. Read-only accounts preserve single-writer ownership. | Internal service APIs are rejected by the requested no-service-request constraint. The exception requires architecture approval before implementation. |
