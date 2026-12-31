# Research: Direct Fanout Data Access

## Decisions

### Read relationships from Neo4j

- **Decision**: Fanout Service reads celebrity follower counts and follower IDs
  directly from Neo4j using a parameterized graph query. The contract uses
  `(:User {id})-[:FOLLOWS]->(:User {id})`, with edge direction from follower to
  followed author.
- **Rationale**: This is the user's explicit source and avoids a remote
  Social Graph service dependency. The existing fanout rule counts incoming
  follows and skips push delivery when the count is greater than or equal to the
  configured threshold.
- **Alternatives considered**: Calling the monolith's Social Graph port over
  HTTP was rejected by the user. Reading the existing relational
  `relationships` table would not satisfy the requested Neo4j source.

### Read recipient preferences directly from PostgreSQL

- **Decision**: Use a service-owned, read-only JPA model that maps the existing
  `user_settings` table and its mute/block collections. Fetch settings in
  bounded batches and apply filtering in Fanout Service.
- **Rationale**: The monolith's `UserSettingsEntity` maps `user_id`,
  `mutedUserIds`, `blockedUserIds`, and `visibility`. `UserQueryService`
  excludes muted and blocked authors and `private` visibility; when a settings
  row is absent it allows the recipient. A service-owned mapping avoids importing
  monolith code while querying the same PostgreSQL data directly.
- **Alternatives considered**: Calling `UserQueryPort` over HTTP was rejected
  by the user. A cache was rejected because stale preferences could change
  recipient eligibility.

### Keep data access read-only and independent

- **Decision**: Use separate Neo4j and PostgreSQL connections with read-only
  credentials. Do not create a distributed transaction across the stores; each
  lookup observes its source at query time. Any required query failure fails
  fanout processing and remains eligible for RabbitMQ retry.
- **Rationale**: The two databases have different owners and do not share a
  transaction manager. Read-only credentials enforce single-writer ownership
  more strongly than application annotations alone.
- **Alternatives considered**: Cross-store writes, fallback to another service,
  and success-shaped empty results were rejected because they change ownership
  or can silently omit eligible recipients.

### Preserve downstream behavior

- **Decision**: Keep the current `PostPublished` and `FanoutPostToUser`
  contracts. Fanout Service consumes `PostPublished` and publishes
  `FanoutPostToUser`; the separate fanout worker consumes delivery messages and
  performs feed writes. Fanout Service has no delivery-queue listener or
  feed-write HTTP client.
- **Rationale**: The service boundary keeps fanout decision and publishing
  separate from per-recipient delivery and timeline writes.
- **Alternatives considered**: Keeping delivery consumption and feed-write
  handling in Fanout Service was rejected because the worker repository owns
  those responsibilities.

### Use Boot-managed store integrations

- **Decision**: Use Spring Boot's Neo4j auto-configuration and Spring Data
  JPA/PostgreSQL auto-configuration with runtime connection settings. Disable schema
  generation for Fanout Service and explicitly scope persistence repositories
  to the service's read model.
- **Rationale**: Spring Boot documents auto-configuration for Neo4j and
  connection configuration through `spring.neo4j.*` and `spring.datasource.*`.
  Existing service already targets Spring Boot 4.2.1 and Java 25.
- **Alternatives considered**: Hand-managed driver and pool setup were rejected
  because they duplicate Boot-managed lifecycle and health integration.

## Verified Repository Evidence

| Evidence                                                                                                                                                                       | Observation                                                                                                                                                      | Design consequence                                                                                                      |
|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------|
| Graphify `def RelationshipEntity` and `def SocialGraphPort`; `NewsFeedSystemDesign/src/main/java/com/example/newsfeedsystemdesign/modules/socialgraph/RelationshipEntity.java` | The monolith currently maps `relationships` through JPA fields `id`, `followerId`, `followeeId`, and `createdAt`.                                                | Do not assume the monolith currently writes Neo4j; require a populated graph source as an external prerequisite.        |
| `NewsFeedSystemDesign/src/main/java/com/example/newsfeedsystemdesign/modules/socialgraph/RelationshipRepository.java` and `SocialGraphPort.java`                               | Celebrity count is `countByFolloweeId`; followers are records with the requested author as `followeeId`. `NewsFeedProperties` defaults the threshold to `10000`. | Query incoming `FOLLOWS` relationships and preserve `>= threshold`.                                                     |
| Graphify `def UserSettingsEntity` and `def UserQueryPort`; `NewsFeedSystemDesign/src/main/java/com/example/newsfeedsystemdesign/modules/identity/UserSettingsEntity.java`      | User settings are JPA-owned fields: `userId`, muted IDs, blocked IDs, and visibility.                                                                            | Create a service-owned read mapping for the existing PostgreSQL schema.                                                 |
| `NewsFeedSystemDesign/src/main/java/com/example/newsfeedsystemdesign/modules/identity/UserQueryPort.java`                                                                      | Eligibility rejects muted/blocked authors and case-insensitive `private`; missing settings default to eligible.                                                  | Preserve these rules and the missing-row default exactly.                                                               |
| `News-Feed-Fanout-Service/pom.xml`                                                                                                                                             | Existing target uses Java 25 and Spring Boot 4.2.1. The service uses RabbitMQ for the input listener and delivery publisher.                                     | Add only required Neo4j and PostgreSQL/JPA dependencies; retain RabbitMQ publishing and remove feed-write HTTP support. |
| `NewsFeedSystemDesign/src/main/resources/application.yaml`                                                                                                                     | No Neo4j/PostgreSQL connection configuration is present there; JPA schema/data configuration is otherwise environment/profile-owned.                             | Do not edit monolith configuration; service receives its own runtime connection properties.                             |

Graphify was used to locate the relationship, settings, and port definitions.
The checked-in source remains authoritative for exact filtering and threshold
behavior.

## External References

- Spring Boot, [Working with NoSQL Technologies](https://docs.spring.io/spring-boot/reference/data/nosql.html): Neo4j
  auto-configuration and runtime properties.
- Spring Boot, [SQL Databases](https://docs.spring.io/spring-boot/reference/data/sql.html): datasource properties and
  SQL access patterns.
- Spring Data Neo4j, [Reference Documentation](https://docs.spring.io/spring-data/neo4j/reference/): parameterized graph
  reads and transaction support.

## Risks and Prerequisites

- The repository contains no Neo4j node/relationship mapping or data
  synchronization. The supplied Neo4j instance must already expose the
  documented graph shape and current data; otherwise this feature cannot
  preserve recipient parity.
- PostgreSQL's physical collection-table names must be confirmed against the supplied
  schema before enabling the service-owned JPA mapping. Do not run DDL or schema
  migration from Fanout Service.
- Direct reads are a documented exception to Constitution Principle IV.
  Record architecture approval before implementation.
- The previous service-only extraction still lacks a monolith event publisher
  and a deployed fanout worker. This feature does not implement those external
  components; live cutover requires both.
