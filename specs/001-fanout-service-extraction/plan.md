# Implementation Plan: Fanout Service Extraction

**Branch**: `001-fanout-service-extraction` | **Date**: 2026-12-25 | **Spec**: [spec.md](spec.md)

**Input**: Extract fanout into the existing Java 25 / Spring Boot 4 Fanout Service. Use RabbitMQ for asynchronous delivery and preserve current feed behavior.

## Summary

Implement the fanout decision and delivery consumers in the existing
`Fanout Service`, without editing the monolith. The service consumes the
existing `PostPublished` payload, applies the current celebrity and recipient
rules through transport-backed ports, publishes `FanoutPostToUser` work, and
requests timeline updates through the documented private-port contract.

Graphify and source verification found that the monolith currently uses local
Spring events, JPA-backed social graph and user settings, and a process-local
timeline cache. It has no RabbitMQ event publisher or private fanout HTTP
adapters. The explicit user constraint forbids adding them, so this change
implements only the service side; it does not perform runtime cutover.
RabbitMQ is used by Fanout Service. Redis and Neo4j are not used because the
monolith does not use them for these owned data paths.

## Technical Context

**Language/Version**: Java 25; existing Fanout Service uses Spring Boot 4.2.1.

**Primary Dependencies**: Spring AMQP/RabbitMQ, Spring MVC, and Actuator.

**Storage**: Fanout Service does not access domain storage. Existing
relationship, settings, and timeline data remain untouched in the monolith.

**Testing**: Existing JUnit 5/Mockito tests in both Maven projects; add focused
unit, internal-port contract, RabbitMQ integration, retry, and regression tests.

**Target Platform**: Java 25 services on the existing deployment platform.
RabbitMQ is an assumed existing dependency; provisioning and deployment changes
are out of scope.

**Project Type**: Existing Spring Boot web service plus existing modular
monolith.

**Performance Goals**: Preserve existing fanout outcomes and asynchronous
behavior. No new throughput or latency target is specified; compare against
the current behavior and avoid unbounded queues or recipient batches.

**Constraints**: Preserve public API and event payloads. Do not edit any
monolith code. Fanout Service must not access monolith databases or cache
directly; it uses the private service-to-service contract documented in
`contracts/internal-port-adapters.md`. The monolith currently does not expose
that contract or publish the event to RabbitMQ, so production cutover and
redelivery safety cannot be claimed in this service-only change.

**Scale/Scope**: Extract `FanoutOrchestrator` only. Do not extract Identity,
Social Graph, Feed, or Notification modules.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- **Domain boundaries**: Pass. Fanout uses explicit internal representations
  of `SocialGraphPort`, `UserQueryPort`, and `FeedWritePort`; no direct database
  or cache access.
- **Modular monolith before extraction**: Pass. This is the approved extraction
  of the Fanout bounded context into the existing service.
- **Technology choice**: Pass. The target is Java 25 / Spring Boot 4.2.1.
- **Data ownership and compatibility**: Pass with private transport adapters.
  Existing event and public API shapes remain unchanged; existing storage stays
  with its current owner.
- **Quality and operations**: Pass. Tests cover parity, contract behavior,
  duplicates, retries, and failure handling. RabbitMQ availability and
  publication retry behavior must be observable.

No constitution exception is required. Neo4j and Redis are intentionally not
introduced into this feature's data path because the source of truth remains in
the monolith.

## Project Structure

### Documentation (this feature)

```text
specs/001-fanout-service-extraction/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── post-published-rabbitmq.md
│   ├── fanout-post-to-user.md
│   └── internal-port-adapters.md
└── tasks.md
```

### Source Code

```text
NewsFeedSystemDesign/
├── contracts/openapi.yaml
├── src/main/java/com/example/newsfeedsystemdesign/modules/
│   ├── fanout/FanoutOrchestrator.java              # remove after cutover
│   ├── post/PostCommandPort.java                   # keep local event and add relay
│   ├── notification/NotificationListener.java      # remains local
│   ├── socialgraph/SocialGraphPort.java             # expose private adapter
│   ├── identity/UserQueryPort.java                  # expose private adapter
│   └── feed/FeedWritePort.java                      # expose private idempotent adapter
└── src/test/java/com/example/newsfeedsystemdesign/
    └── modules/fanout/                              # parity and relay tests

Fanout Service/
├── pom.xml
├── src/main/resources/application.yaml
├── src/main/java/com/example/fanout_service/        # Rabbit consumers,
│                                                    # fanout logic, port clients
└── src/test/java/com/example/fanout_service/        # unit and integration tests
```

**Structure Decision**: Change only the existing Fanout Service. The monolith
remains untouched and continues its current event handling. Fanout Service owns
its RabbitMQ consumers, fanout decisions, and per-recipient work dispatch.
Private adapter and event-publisher integration is a separate prerequisite for
cutover.

## Complexity Tracking

No constitution violations or additional project are proposed.
