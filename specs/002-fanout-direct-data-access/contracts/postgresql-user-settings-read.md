# PostgreSQL User Settings Read Contract

Fanout Service directly reads the existing PostgreSQL user-settings data. No Identity
service request is made. The connection uses a read-only PostgreSQL account.

## Physical Mapping

The PostgreSQL schema follows the Modulith JPA entities `UserEntity` and
`UserSettingsEntity`. With the application's snake-case physical naming
strategy, the read mapping is:

| Table                            | Columns                        |
|----------------------------------|--------------------------------|
| `users`                          | `id`, `username`, `avatar_url` |
| `user_settings`                  | `user_id`, `visibility`        |
| `user_settings_muted_user_ids`   | `user_id`, `muted_user_ids`    |
| `user_settings_blocked_user_ids` | `user_id`, `blocked_user_ids`  |

The collection tables use `user_id` to reference `user_settings.user_id`. The
service read models map these names explicitly and must not run schema creation
or migration. The runtime PostgreSQL schema must match this mapping.

## Logical Fields

The mapping follows the existing Modulith entities:

- `users.id`, `users.username`, and `users.avatar_url` map to the user read model.
- `user_settings.user_id`: recipient identifier and settings-row key.
- `muted_user_ids`: author IDs muted by the recipient.
- `blocked_user_ids`: author IDs blocked by the recipient.
- `visibility`: recipient visibility, defaulting to `public`.

## Eligibility

For each candidate recipient:

- Exclude when `author_id` is in `muted_user_ids`.
- Exclude when `author_id` is in `blocked_user_ids`.
- Exclude when `visibility` equals `private`, case-insensitively.
- If no settings row exists, retain the existing default and allow the recipient.

Read settings in bounded batches rather than issuing one remote service request
per follower. Database errors propagate; incomplete reads must not become an
empty settings result or default-eligible result.
