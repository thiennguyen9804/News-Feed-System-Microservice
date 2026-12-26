# MySQL User Settings Read Contract

Fanout Service directly reads the existing MySQL user-settings data. No Identity
service request is made. The connection uses a read-only MySQL account.

## Logical Fields

The read mapping follows the existing monolith entity:

- `user_id`: recipient identifier.
- `muted_user_ids`: author IDs muted by the recipient.
- `blocked_user_ids`: author IDs blocked by the recipient.
- `visibility`: recipient visibility, defaulting to `public`.

The service-owned mapping must match the physical table and collection-table
names in the supplied MySQL schema. It must not run schema creation or migration.

## Eligibility

For each candidate recipient:

- Exclude when `author_id` is in `muted_user_ids`.
- Exclude when `author_id` is in `blocked_user_ids`.
- Exclude when `visibility` equals `private`, case-insensitively.
- If no settings row exists, retain the existing default and allow the recipient.

Read settings in bounded batches rather than issuing one remote service request
per follower. Database errors propagate; incomplete reads must not become an
empty settings result or default-eligible result.
