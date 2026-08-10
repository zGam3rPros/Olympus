# Olympus Prison

Local development workspace for the Olympus Prison Minecraft server.

## Current baseline

- Minecraft/Paper 26.2
- Java 25
- PrisonCore `0.1.0-SNAPSHOT`
- PostgreSQL 17 (Docker Compose)
- LuckPerms 5.5
- Seasons have no automatic end date. They close only through an explicit Owner action.

## Important boundaries

- PrisonCore owns gameplay ranks A-Z, Prestige, economy and progression.
- LuckPerms owns permissions, staff groups and VIP group presentation.
- Values marked `BALANCE V1` are provisional and editable in YAML.
- Crate loot, daily rewards, final spawn, anticheat, OlympusPack and sensitive-item
  fingerprints remain pending by explicit decision.

## First local run

1. Read `docs/DECISIONS.md` and `docs/PERMISSIONS.md`.
2. Install Docker Desktop if it is not already available.
3. Start PostgreSQL with `scripts\start-database.cmd`.
4. Read Mojang's EULA, then change `server/eula.txt` to `eula=true` yourself.
5. Build with `scripts\build.cmd`.
6. Start the server with `scripts\start-server.cmd`.
7. Join `localhost:25565` from Minecraft Java Edition 26.2.

The first usable milestone is a clean Paper boot with LuckPerms and PrisonCore,
followed by account/Season profile persistence.

The `.cmd` launchers bypass PowerShell script restrictions only for the selected
Olympus command. They do not modify the computer-wide execution policy.

See `docs/NOT_IN_GITHUB.md` for the complete inventory of local files and
external dependencies intentionally excluded from GitHub.

For a fresh Linux staging VPS, run `scripts/setup-vps.sh`. It downloads the
pinned Paper, LuckPerms and EssentialsX builds, verifies their SHA-256 hashes,
builds PrisonCore and installs the versioned Olympus plugin configuration.

If WSL was just enabled, restart Windows once and run
`scripts\finish-setup-after-reboot.cmd`. It installs Docker Desktop, waits for
the engine, and starts the Olympus PostgreSQL container.
