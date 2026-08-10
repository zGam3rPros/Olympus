# Olympus implementation decisions

## Confirmed by the Owner

- Localhost means a local Minecraft Paper server.
- Seasons are indefinite and never close automatically.
- Crate loot and daily reward tables are deferred until core progression exists.
- Rank, Prestige, enchant and XP formulas are designed by PrisonCore and remain
  easy to edit as `BALANCE V1` configuration.
- External anticheat, final map/spawn and OlympusPack are deferred.
- A temporary generated world and spawn are acceptable during development.
- Private Vault accepts every supported item except the persistent Olympus pickaxe.
- Trades may include Money, Tokens, Keys, permitted items and temporary VIP.
- Sensitive-item serialization/fingerprinting is deferred; item trades remain
  disabled until that validation layer exists.
- LuckPerms is the permission provider.
- Owner-approved V1 revision (2026-08-10): Token Finder starts at 20% proc
  chance per valid direct block and scales to a maximum of 60%.

## Technical baseline

- Gradle Kotlin DSL with a project-local Gradle distribution.
- Java 25 project-local JDK.
- Paper 26.2.
- PostgreSQL with HikariCP and Flyway.
- JUnit and Testcontainers for tests.
- YAML configuration separated by domain.
- No Spring or heavyweight dependency-injection framework.

## Pending by design

`TBD` means "to be decided". A TBD feature may have an interface or disabled
configuration, but must not receive invented production behavior.

- Optional future Season closure criteria and production schedule. V1 remains
  indefinite and has no automatic closure.
- Final crate and daily reward loot.
- Final spawn/map coordinates and external world assets.
- Anticheat selection.
- OlympusPack assets and final GUI presentation.
- Sensitive-item canonical serialization and cryptographic fingerprint policy.
