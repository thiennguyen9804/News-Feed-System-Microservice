# Graph Report - NewsFeedSystemDesign  (2026-12-25)

## Corpus Check
- 163 files · ~78,933 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 8 file(s) not represented in the graph (top: (none) 3, .properties 1, .jsonl 1)

## Summary
- 878 nodes · 1720 edges · 62 communities (29 shown, 33 thin omitted)
- Extraction: 92% EXTRACTED · 8% INFERRED · 0% AMBIGUOUS · INFERRED: 129 edges (avg confidence: 0.85)
- Token cost: 0 AST tokens; semantic-agent usage was not reported

## Community Hubs (Navigation)
- Feed Publishing Types and Tests
- Spec Kit Python Tooling
- Spring Services and Fanout Tests
- Python Runtime Helpers
- Cucumber Feed Scenarios
- JWT Authorization
- Spec Kit Bash Scripts
- Workflow Input Schemas
- Spec Kit Workflow Definitions
- Post API Contracts
- Feed Retrieval and Hydration
- Feed Timeline Cache
- JWT and Performance Profiles
- Testing Suite Artifacts
- Application Runtime Configuration
- SQLite Datasource Configuration
- SQLite Seed Data Schema
- Cursor Pagination
- JWT Security Profiles
- Fanout Architecture and Principles
- Identity Domain Model
- Caching and Messaging Architecture
- Cucumber Test Runner
- Feed Query and Hydration
- Notifications and Social Graph
- Feed Publishing API Contract
- Post Module Design
- Feature Specification Templates
- Feature Plan and Task Templates
- Spring Boot Application
- OpenAPI Quickstart Concepts
- k6 Feed Load Testing
- Error Handling Requirements
- Spec Kit Analysis Skill
- Spec Kit Checklist Skill
- Spec Kit Clarification Skill
- Spec Kit Constitution Skill
- Spec Kit Convergence Skill
- Spec Kit Implementation Skill
- Spec Kit Planning Skill
- Spec Kit Specification Skill
- Spec Kit Task Generation Skill
- Junie Analysis Command
- Junie Checklist Command
- Junie Clarification Command
- Junie Constitution Command
- Junie Convergence Command
- Junie Implementation Command
- Junie Planning Command
- Junie Specification Command
- Junie Task Command
- Constitution Template and Governance
- Timeline Cache Quality Checklist
- Feed Publishing Setup and Flow
- Create Post Request Model
- Create Post Response Model
- JWT Quality Checklist
- SQLite Quality Checklist
- Pagination Quality Checklist
- Java Package Namespace

## God Nodes (most connected - your core abstractions)
1. `NewsFeedProperties` - 25 edges
2. `resolve_template_content()` - 20 edges
3. `TemplateResolutionError` - 18 edges
4. `main()` - 16 edges
5. `CacheClient` - 16 edges
6. `Feed Retrieval Flow` - 15 edges
7. `create-new-feature.sh script` - 14 edges
8. `get_feature_paths()` - 14 edges
9. `FeedController` - 14 edges
10. `Core Logic Unit BDD and k6 Testing Suite` - 14 edges

## Surprising Connections (you probably didn't know these)
- `Fanout Module` --conceptually_related_to--> `Module Communication Uses Explicit Contracts`  [EXTRACTED]
  docs/ARCHITECTURE.md → .specify/memory/constitution.md
- `Feed Module` --conceptually_related_to--> `Workloads Remain Bounded and Scalable`  [EXTRACTED]
  docs/ARCHITECTURE.md → .specify/memory/constitution.md
- `Post Module` --conceptually_related_to--> `Bounded Contexts Own Their Data`  [EXTRACTED]
  docs/ARCHITECTURE.md → .specify/memory/constitution.md
- `Bounded Contexts Own Their Data` --rationale_for--> `Social Graph Module`  [EXTRACTED]
  .specify/memory/constitution.md → docs/ARCHITECTURE.md
- `ID-Only Cross-Module References` --rationale_for--> `Bounded Contexts Own Their Data`  [EXTRACTED]
  specs/001-newsfeed-openapi-entities/research.md → .specify/memory/constitution.md

## Import Cycles
- None detected.

## Hyperedges (group relationships)
- **Newsfeed Write Path** — newsfeedsystemdesign_docs_architecture_post_module, newsfeedsystemdesign_docs_architecture_postpublished, newsfeedsystemdesign_docs_architecture_fanout_module, newsfeedsystemdesign_docs_architecture_fanoutposttouser, newsfeedsystemdesign_docs_architecture_message_queue [EXTRACTED 1.00]
- **Bounded Module Evolution** — newsfeedsystemdesign_docs_architecture_identity_module, newsfeedsystemdesign_docs_architecture_social_graph_module, newsfeedsystemdesign_docs_architecture_post_module, newsfeedsystemdesign_docs_architecture_fanout_module, newsfeedsystemdesign_docs_architecture_feed_module, newsfeedsystemdesign_docs_architecture_notification_module [EXTRACTED 1.00]
- **OpenAPI Contract Feature** — newsfeedsystemdesign_specs_001_newsfeed_openapi_entities_spec_openapi_3_0_3_entity_contract, newsfeedsystemdesign_specs_001_newsfeed_openapi_entities_data_model_post, newsfeedsystemdesign_specs_001_newsfeed_openapi_entities_data_model_hydratedfeeditem, newsfeedsystemdesign_specs_001_newsfeed_openapi_entities_data_model_feedpageresponse, newsfeedsystemdesign_specs_001_newsfeed_openapi_entities_data_model_postpublished_contract, newsfeedsystemdesign_specs_001_newsfeed_openapi_entities_data_model_fanoutposttouser_contract [EXTRACTED 1.00]
- **Feed Retrieval and Hydration Flow** — newsfeedsystemdesign_specs_003_feed_retrieval_hydration_spec_timelineentry, newsfeedsystemdesign_specs_003_feed_retrieval_hydration_spec_read_time_celebrity_merge, newsfeedsystemdesign_specs_003_feed_retrieval_hydration_spec_batched_hydration, newsfeedsystemdesign_specs_003_feed_retrieval_hydration_spec_mute_block_and_visibility_filtering, newsfeedsystemdesign_specs_003_feed_retrieval_hydration_spec_iso_8601_cursor_pagination [EXTRACTED 1.00]
- **Complementary Feed Testing Layers** — newsfeedsystemdesign_specs_004_testing_suite_spec_junit_5_and_mockito_unit_tests, newsfeedsystemdesign_specs_004_testing_suite_spec_cucumber_bdd_suite, newsfeedsystemdesign_specs_004_testing_suite_spec_k6_feed_load_test [EXTRACTED 1.00]
- **Permissive Local and Performance Authentication** — newsfeedsystemdesign_specs_005_dev_perf_jwt_auth_spec_default_and_perf_spring_profiles, newsfeedsystemdesign_specs_005_dev_perf_jwt_auth_spec_non_empty_bearer_token_authentication, newsfeedsystemdesign_specs_005_dev_perf_jwt_auth_research_bearertokenfilter, newsfeedsystemdesign_specs_005_dev_perf_jwt_auth_spec_perf_profile_rate_limit_relaxation [EXTRACTED 1.00]
- **JWT authentication across default and performance profiles** — newsfeedsystemdesign_specs_006_real_jwt_auth_spec_default_profile_jwt_validation, newsfeedsystemdesign_specs_006_real_jwt_auth_spec_hs256_jwt_validation, newsfeedsystemdesign_specs_006_real_jwt_auth_spec_jwt_sub_user_id, newsfeedsystemdesign_specs_006_real_jwt_auth_spec_perf_profile_bearer_bypass, newsfeedsystemdesign_specs_006_real_jwt_auth_spec_jwtsecurityconfig, newsfeedsystemdesign_specs_006_real_jwt_auth_spec_perfsecurityconfig [EXTRACTED 1.00]
- **Tables populated by the SQLite seed flow** — newsfeedsystemdesign_specs_007_sqlite_profile_seed_spec_sqlite_seed_script, newsfeedsystemdesign_specs_007_sqlite_profile_seed_data_model_users_table, newsfeedsystemdesign_specs_007_sqlite_profile_seed_data_model_user_settings_table, newsfeedsystemdesign_specs_007_sqlite_profile_seed_data_model_relationships_table, newsfeedsystemdesign_specs_007_sqlite_profile_seed_data_model_posts_table [EXTRACTED 1.00]
- **Repository and service participants in bounded cursor pagination** — newsfeedsystemdesign_specs_008_db_cursor_pagination_spec_feed_query_service, newsfeedsystemdesign_specs_008_db_cursor_pagination_spec_timeline_entry_repository, newsfeedsystemdesign_specs_008_db_cursor_pagination_spec_post_repository, newsfeedsystemdesign_specs_008_db_cursor_pagination_spec_post_query_port, newsfeedsystemdesign_specs_008_db_cursor_pagination_spec_createdat_cursor, newsfeedsystemdesign_specs_008_db_cursor_pagination_spec_page_size_plus_one [EXTRACTED 1.00]
- **Cache-backed feed timeline design artifacts** — newsfeedsystemdesign_specs_009_cache_feed_timeline_spec_document, newsfeedsystemdesign_specs_009_cache_feed_timeline_plan_document, newsfeedsystemdesign_specs_009_cache_feed_timeline_data_model_document, newsfeedsystemdesign_specs_009_cache_feed_timeline_research_document, newsfeedsystemdesign_specs_009_cache_feed_timeline_tasks_document [EXTRACTED 1.00]
- **Manual Feed Publishing Smoke Check** — specs_002_feed_publishing_fanout_quickstart_manual_smoke_check, specs_002_feed_publishing_fanout_quickstart_feed_publishing_endpoint, specs_002_feed_publishing_fanout_quickstart_bearer_token_authorization, specs_002_feed_publishing_fanout_quickstart_json_post_payload, specs_002_feed_publishing_fanout_quickstart_created_response, specs_002_feed_publishing_fanout_quickstart_post_response_fields [EXTRACTED 1.00]

## Communities (62 total, 33 thin omitted)

### Community 0 - "Feed Publishing Types and Tests"
Cohesion: 0.06
Nodes (17): FanoutOrchestrator, FeedQueryService, FeedWritePort, UserQueryPort, UserQueryService, NotificationListener, PostService, SocialGraphPort (+9 more)

### Community 1 - "Spec Kit Python Tooling"
Cohesion: 0.05
Nodes (52): Args, _available_docs(), _check_dir(), _check_file(), _dir_has_entries(), _json_line(), main(), _parse_args() (+44 more)

### Community 2 - "Spring Services and Fanout Tests"
Cohesion: 0.07
Nodes (15): CucumberSpringConfig, CachedTimeline, FeedWriteService, TimelineEntry, PostQueryPort, PostQueryService, PostRepository, CacheClient (+7 more)

### Community 3 - "Python Runtime Helpers"
Cohesion: 0.06
Nodes (31): _anchor(), _link_labels(), _main(), replace_section(), SectionCandidate, SectionDiagnostic, SectionReplacementError, validate_section_selector() (+23 more)

### Community 4 - "Cucumber Feed Scenarios"
Cohesion: 0.08
Nodes (15): FeedStepDefinitions, UserEntity, UserRepository, UserSettingsEntity, UserSettingsRepository, NotificationLogEntity, NotificationLogRepository, PostEntity (+7 more)

### Community 5 - "JWT Authorization"
Cohesion: 0.09
Nodes (6): JwtTokenValidator, PerfSecurityConfig, PermissiveBearerFilter, SecurityConfig, JwtBearerFilter, JwtTokenValidatorTest

### Community 6 - "Spec Kit Bash Scripts"
Cohesion: 0.12
Nodes (32): check-prerequisites.sh script, check_dir(), check_file(), find_specify_root(), format_speckit_command(), get_current_branch(), get_feature_paths(), get_invoke_separator() (+24 more)

### Community 7 - "Workflow Input Schemas"
Cohesion: 0.05
Nodes (37): args, inputs, integration, spec, speckit_review_plan_verdict, speckit_review_spec_verdict, default, prompt (+29 more)

### Community 8 - "Spec Kit Workflow Definitions"
Cohesion: 0.05
Nodes (37): args, inputs, integration, spec, speckit_review_plan_verdict, speckit_review_spec_verdict, default, prompt (+29 more)

### Community 9 - "Post API Contracts"
Cohesion: 0.12
Nodes (5): FeedController, RateLimitExceededException, WindowCounter, FeedQueryPort, PostCommandPort

### Community 10 - "Feed Retrieval and Hydration"
Cohesion: 0.12
Nodes (21): Feed Retrieval Specification Checklist, Feed Retrieval Module Ports and Entities, FeedQueryPort, GET /v1/me/feed, PostQueryPort, SocialGraphPort, UserQueryPort, Feed Retrieval Implementation Plan (+13 more)

### Community 11 - "Feed Timeline Cache"
Cohesion: 0.13
Nodes (24): CachedTimeline, Spec Kit Data-Model Command, Feed Page, Feed Timeline Cache Key, TimelineEntry, Atomic Per-Owner Cache Mutation, Feed-Owned Cache-Only Timeline Architecture, CacheClient Abstraction (+16 more)

### Community 12 - "JWT and Performance Profiles"
Cohesion: 0.14
Nodes (18): JWT Auth Specification Checklist, SecurityConfig, JWT Auth Implementation Plan, Perf Profile Quickstart, BearerTokenFilter, JWT Auth Configuration Decisions, Default and Perf Spring Profiles, FR-001 Profile-Scoped Bearer Authentication (+10 more)

### Community 13 - "Testing Suite Artifacts"
Cohesion: 0.19
Nodes (16): Testing Suite Specification Checklist, Testing Suite Artifacts, Testing Suite Implementation Plan, Testing Suite Quickstart, Testing Suite Design Decisions, Async Fanout Completion, Core Logic Coverage, Cucumber BDD Suite (+8 more)

### Community 14 - "Application Runtime Configuration"
Cohesion: 0.11
Nodes (17): name, rate-limit-per-minute, celebrity-threshold, max-timeline-size, defer-datasource-initialization, newsfeed, edge, fanout (+9 more)

### Community 15 - "SQLite Datasource Configuration"
Cohesion: 0.12
Nodes (15): driver-class-name, url, ddl-auto, dialect, data-locations, mode, defer-datasource-initialization, hibernate (+7 more)

### Community 16 - "SQLite Seed Data Schema"
Cohesion: 0.20
Nodes (14): posts Table, relationships Table, Seeded SQLite Data Model, user_settings Table, users Table, SQLite Profile and Seed Implementation Plan, SQLite Profile Quickstart, SQLite JDBC and Hibernate Dialect Dependencies (+6 more)

### Community 17 - "Cursor Pagination"
Cohesion: 0.21
Nodes (14): FeedQueryPort, Bounded Feed Queries, Feed Query Pagination Test Command, Spring Data JPA Cursor Query Methods, createdAt Cursor Predicate, Database-Level Cursor and Limit Pagination, FeedQueryService, FeedQueryServiceTest (+6 more)

### Community 18 - "JWT Security Profiles"
Cohesion: 0.17
Nodes (13): Configurable HS256 JWT Secret, Cucumber BDD Perf Profile, Security Profile Split, Default Profile JWT Startup, Perf Profile k6 Startup, JJWT 0.12.6 Signed Claims Parser, Default Profile JWT Validation, HS256 JWT Signature and Expiration Validation (+5 more)

### Community 20 - "Fanout Architecture and Principles"
Cohesion: 0.24
Nodes (4): Fanout Module, FanoutPostToUser, FanoutPostToUser Contract, Fanout Queue Data

### Community 21 - "Identity Domain Model"
Cohesion: 0.20
Nodes (6): Identity Module, UserProfile, UserSettings, OpenAPI 3.0.3 Entity Contract, Supporting Event and Context Stories, Identity Persistence Entities

### Community 22 - "Caching and Messaging Architecture"
Cohesion: 0.22
Nodes (5): CacheClient, EventBus, Message Queue, PostPublished, PostPublished Contract

### Community 24 - "Feed Query and Hydration"
Cohesion: 0.29
Nodes (5): Feed Module, FeedPageResponse, HydratedFeedItem, TimelineEntry, Timeline Persistence and Cache

### Community 25 - "Notifications and Social Graph"
Cohesion: 0.29
Nodes (6): Notification Module, Social Graph Module, Relationship, Notification Log Entity, Social Graph Persistence Entities, Async Notification Story

### Community 26 - "Feed Publishing API Contract"
Cohesion: 0.29
Nodes (7): Bearer Token Authorization, 201 Created Response, POST /v1/me/feed Endpoint, JSON Post Payload, Manual Smoke Check, Post Response Fields, Spring Boot Application

### Community 27 - "Post Module Design"
Cohesion: 0.33
Nodes (6): Post Module, Post, Post Persistence and Cache, Spring Boot Modular Monolith, Spring Modulith, Publish Post Story

### Community 28 - "Feature Specification Templates"
Cohesion: 0.40
Nodes (6): Checklist Template, Specification Template, OpenAPI Requirements Quality, Core Feed and Post Stories, Fanout Requirements Quality, Hybrid Fanout Story

### Community 29 - "Feature Plan and Task Templates"
Cohesion: 0.40
Nodes (6): Implementation Plan Template, Tasks Template, NewsFeed OpenAPI Implementation Plan, OpenAPI Entity Tasks, Feed Publishing Implementation Plan, Fanout Implementation Tasks

### Community 31 - "OpenAPI Quickstart Concepts"
Cohesion: 0.50
Nodes (4): OpenAPI 3.0.3, OpenAPI Specification, Redocly CLI, Python YAML safe_load

## Knowledge Gaps
- **99 isolated node(s):** `com.example:NewsFeedSystemDesign`, `Spec Kit Analyze Skill`, `Specification Artifact Analysis`, `Spec Kit Checklist Skill`, `Requirements Quality Checklist` (+94 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 258 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **33 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `NewsFeedProperties` connect `Cucumber Feed Scenarios` to `Feed Publishing Types and Tests`, `Spring Services and Fanout Tests`, `JWT Authorization`, `Post API Contracts`?**
  _High betweenness centrality (0.015) - this node is a cross-community bridge._
- **What connects `com.example:NewsFeedSystemDesign`, `Spec Kit Analyze Skill`, `Specification Artifact Analysis` to the rest of the system?**
  _99 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Feed Publishing Types and Tests` be split into smaller, more focused modules?**
  _Cohesion score 0.056886898096304594 - nodes in this community are weakly interconnected._
- **Why does `FeedController` connect `Post API Contracts` to `Feed Publishing Types and Tests`, `Cucumber Feed Scenarios`?**
  _High betweenness centrality (0.006) - this node is a cross-community bridge._
- **Should `Spec Kit Python Tooling` be split into smaller, more focused modules?**
  _Cohesion score 0.05423094904160823 - nodes in this community are weakly interconnected._
- **Why does `CacheClient` connect `Spring Services and Fanout Tests` to `Feed Publishing Types and Tests`?**
  _High betweenness centrality (0.004) - this node is a cross-community bridge._
- **Should `Spring Services and Fanout Tests` be split into smaller, more focused modules?**
  _Cohesion score 0.06521739130434782 - nodes in this community are weakly interconnected._