<!--
Sync Impact Report
Version change: 1.2.0 -> 1.3.0
Modified principles: none
Added principles: VI. Framework and Standard Annotations Before Custom Logic
Modified sections: none
Added sections: none
Removed sections: none
Follow-up TODOs: original ratification date remains unknown
-->

# News Feed System Constitution

## Core Principles

### I. Domain-Aligned Modularity

The system MUST be organized around explicit business capabilities and bounded
contexts. Each module MUST own its domain logic and expose explicit public ports
or domain events. Modules MUST NOT import another module's internals, join across
module-owned data, or access another module's persistence directly. Cross-boundary
references MUST use identifiers, not another module's ORM entities. These rules
keep boundaries enforceable in a monolith and portable to services.

### II. Modular Monolith Before Service Extraction

New and migrated capabilities MUST begin as independently testable modules in a
modular monolith unless an approved design establishes a need for independent
deployment, scaling, failure isolation, or ownership. A module MUST be extracted
as a microservice only with documented boundary, data ownership, API contract,
operational readiness, and migration or rollback plan. This avoids distributed
system cost before independent operation provides measurable value. Publishing
MUST use an asynchronous EventBus or message-queue abstraction from the start;
the monolith MAY use in-process delivery or a transactional outbox, and extracted
services MUST use a durable broker.

### III. Deliberate Polyglot Technology

Java with Spring Boot, C# with ASP.NET, and TypeScript with NestJS are supported
service stacks. Each independently deployable service MUST use one primary stack.
Modules inside one monolith MUST follow its runtime and build constraints unless
an approved design justifies a polyglot boundary. New stack selection MUST
document its domain or operational benefit; duplicating a stack without a clear
benefit is prohibited. Stack diversity MUST NOT weaken shared architecture,
security, API, or quality requirements.

### IV. Explicit Contracts and Data Ownership

Every module or service MUST expose documented, versioned interfaces. Changes
MUST preserve compatibility or include a consumer migration plan. Each module
or service MUST be the sole writer and owner of its persistent data; other
modules and services MUST use its published contract rather than access its data
directly. In the monolith, module-owned tables or schemas and cache keyspaces
MUST remain isolated. These rules allow modules to evolve and services to be
deployed independently.

### V. Verifiable Quality and Operations

Changes MUST include automated tests appropriate to their boundaries when the
user explicitly asks for test creation. Agents MUST NOT write, modify, or
generate tests until the user explicitly asks them to. When authorized, module
contracts and service integrations MUST have focused integration or contract
tests. Deployable services MUST provide structured logs, health signals, and
actionable error reporting. Tests and operational signals MUST verify behavior,
not merely implementation details.

### VI. Framework and Standard Annotations Before Custom Logic

When a Spring Boot, Spring Framework, or Java/Jakarta standard annotation
expresses required behavior and is invoked on the actual execution path, the
implementation MUST use that annotation instead of duplicating the same behavior
in custom code. If no suitable annotation exists, or the annotation does not
fully enforce the requirement on the actual execution path, the remaining logic
MUST be implemented in a focused custom class or method. An annotation MUST NOT
be treated as enforcement merely because it appears on a type or field; its
framework integration and invocation MUST be present. For example, validation
annotations only enforce constraints when Bean Validation is available and the
object is actually validated.

## Architecture and Technology Constraints

The architecture MUST support a staged transition from the existing monolith to
domain-aligned modules and, where justified, independently deployable services.
The supported stacks are Java with Spring Boot, C# with ASP.NET, and TypeScript
with NestJS. Cross-stack communication MUST use documented contracts and MUST
NOT rely on shared implementation details. A design proposing another stack,
shared service database, or cross-boundary dependency MUST document its rationale
and receive review before implementation.

Authentication and rate limiting MUST run at the stateless API edge, not inside
domain modules. Cache adapters MUST isolate the News Feed, Content, Social Graph,
Action, and Counters keyspaces. Feed timelines MUST store post identifiers and
timestamps only; per-owner append and trim operations MUST be atomic. Feed reads
MUST return an empty timeline on a timeline-cache miss and MUST NOT fall back to
database timeline reads. Hydration MUST use the owning modules' public query
ports. These constraints and module responsibilities are defined in
`NewsFeedSystemDesign/docs/ARCHITECTURE.md`; approved architecture changes MUST
update that document and this constitution when they change a governing rule.

## Development Workflow

Feature specifications and implementation plans MUST identify affected domain
modules, boundary changes, data ownership, API compatibility, event delivery,
cache behavior, and migration impact. Pull requests MUST demonstrate compliance
with these principles and pass relevant existing automated tests. Agents MUST
NOT create, modify, or generate test files without an explicit user request.
Changes to service boundaries MUST include integration or contract-test coverage
when the user authorizes test creation. Reviewers MUST require documented
rationale for exceptions and record accepted exceptions with their scope.

## Governance

This constitution governs architecture and delivery decisions. Amendments MUST
be reviewed and approved through the project's normal change-review process.
Every amendment MUST update the version and last-amended date, and MUST state any
necessary migration or follow-up work. Reviewers MUST assess compliance with
this constitution for specifications, plans, and code changes; exceptions MUST
be explicitly justified and approved.

Versioning uses semantic versioning: MAJOR for incompatible governance changes,
MINOR for new or materially expanded principles, and PATCH for clarifications
that do not change requirements. If another project artifact conflicts with
this constitution, the conflict MUST be resolved before implementation proceeds.

**Version**: 1.3.0 | **Ratified**: TODO(RATIFICATION_DATE): original adoption date unknown | **Last Amended**:
2026-12-28