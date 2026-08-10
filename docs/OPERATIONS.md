# Operations policy V1

## Backups

- Local development: one PostgreSQL logical backup before each migration and one
  daily backup while the server is actively used.
- Production baseline: database backup every 6 hours, daily world/config backup,
  and an additional snapshot before updates, migrations or Season operations.
- Retention: 14 days of six-hour database backups, 30 daily backups, and 12 monthly
  backups. Migration and Season-boundary backups are retained permanently unless
  the Owner explicitly archives them elsewhere.
- A backup is not considered valid until a restore test succeeds in a separate database.

## Logs

- Console/application logs: 14 days locally, 30 days in production.
- Detailed transaction, trade, crate, VIP, Prestige, admin and security records:
  retained for the entire Season plus 90 days.
- Aggregated daily economy and telemetry summaries: retained indefinitely.
- Per-block mining events are never persisted.
- Sensitive administrative actions require actor, reason, before/after and audit ID.
