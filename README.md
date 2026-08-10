# Olympus
Olympus primera version
Sí. Este README está pensado para ir en la **raíz del repositorio** como `README.md` y dejarle claro tanto a desarrolladores como a Codex qué es Olympus Prison y qué documentos mandan sobre la implementación.

# ⚡ Olympus Prison

> **Custom Minecraft Prison Server — Olympus Theme**

Olympus Prison is a custom Minecraft Prison server built around a Greek mythology theme.

The project is designed around a custom core plugin, **PrisonCore**, rather than a large collection of independent Prison plugins. PrisonCore owns the primary gameplay systems, economy, progression, private mines, pickaxe mechanics, administration, security, telemetry, events, and integrations required by the server.

---

# 📌 Project Status

**Current Phase:** Technical Development
**Game Design:** `V1.0 FROZEN`
**Architecture:** `PrisonCore Architecture V1 FROZEN`

The gameplay specification and core architecture have already been designed and approved.

They must **not be silently modified during implementation**.

Changes to a `LOCKED` decision require an explicit design revision.

---

# 📚 Source of Truth

The authoritative project documents are located in:

```text
docs/
├── Olympus_Prison_V1.0_Master_Specification.docx
└── Olympus_PrisonCore_Architecture_V1_Frozen.docx
```

These documents define the approved gameplay and technical architecture.

When implementation details conflict with these documents, the documents take priority unless an explicit revision has been approved.

Project rules for AI coding agents are additionally defined in:

```text
AGENTS.md
```

---

# 🏛️ Core Gameplay

The primary progression loop is:

```text
Private Mine
     ↓
Mining
     ↓
AutoSell
     ↓
Money
     ↓
Ranks A → Z
     ↓
Player Prestige
     ↓
P100
```

Mining simultaneously contributes toward:

```text
Mining
├── Money
├── Tokens
├── Pickaxe XP
├── Keys
└── Special Rewards
```

Pickaxe progression follows:

```text
Pickaxe XP
     ↓
Pickaxe Level 1–1000
     ↓
Pickaxe Prestige P0–P10
     ↓
Prestige Points
     ↓
Specialized Builds
```

---

# ⛏️ Pickaxe System

Players use a persistent custom pickaxe.

The V1 enchant system contains:

1. Efficiency
2. Fortune
3. Token Finder
4. Explosive
5. Key Finder
6. Token Greed
7. Lucky Mining
8. Excavation
9. Lucky Block
10. Multiplier
11. Jackhammer
12. Token Storm
13. Key Storm
14. Jackpot

Pickaxe Prestige provides Prestige Points used for specialization.

Available Prestige Perk branches:

```text
Token Mastery
Key Hunter
Overclock
Luck
Devastation
```

Players receive only **10 Prestige Points**, while fully maximizing every branch would require considerably more.

Build specialization is intentional.

---

# 💥 Mining Engine

Mining is handled through a centralized pipeline.

```text
Player breaks block
        ↓
Mine validation
        ↓
MiningEngine
        ↓
MiningResult
        ↓
MiningRewardProcessor
        ↓
Economy / Tokens / XP / Keys / Rewards
```

`MiningEngine` must not directly modify PostgreSQL or unrelated systems.

It receives a `MiningContext` and produces a `MiningResult`.

This separation is critical for performance, testing, security, and offline economy simulations.

---

# 🏛️ Private Mines

Every player receives a private mine.

Private mines exist inside a shared void world:

```text
mines_world
```

Each player is assigned an isolated mine cell.

Mine progression begins at approximately:

```text
35 × 35 × 35
```

and can eventually reach:

```text
75 × 75 × 75
```

All mine blocks have the same base economic value.

Different blocks, palettes, and themes are primarily cosmetic unlocks.

All players may fly inside their private mines.

Mining rewards are calculated directly through AutoSell. Blocks do not need to enter the player's inventory.

---

# 💰 Economy

Olympus uses several primary progression resources.

### Money

Used primarily for:

```text
Rank A → Z
Player Prestige
```

### Tokens

Used primarily for:

```text
Pickaxe Enchants
```

### Keys

Used for:

```text
Crates
```

The economy is centrally controlled by PrisonCore services.

Gameplay systems must not directly mutate economic balances.

---

# 🔑 Crates

Olympus V1 contains:

```text
Mortal
Hero
Demigod
Olympian
Zeus
```

General acquisition hierarchy:

```text
Mortal      → Common mining
Hero        → Mining
Demigod     → Very rare mining
Olympian    → Events / progression / exceptional rewards
Zeus        → Premium / top-tier rewards
```

The monetization philosophy is:

> **P2Fast, not extreme P2Win.**

Paid advantages may accelerate progression moderately but must not create exclusive gameplay systems unavailable to free players.

---

# 👑 VIP Ranks

Olympus VIP progression:

```text
Semi-Dios
Poseidon
Hades
Zeus
```

VIP primarily provides:

* Quality-of-life improvements
* Moderate progression bonuses
* Cosmetics
* Particles
* Themes
* Additional private storage
* Additional convenience features

VIP must not directly provide Prestige Points, Pickaxe Prestige, exclusive enchants, or otherwise bypass the fundamental progression systems.

---

# 🏆 Player Prestige

Player progression consists of:

```text
Ranks A–Z
     ↓
Prestige P1–P100
```

Prestige increases long-term progression and unlocks milestones.

The first player to reach **Prestige 100 during a Season** triggers the special:

```text
LEGEND ASCENSION
```

sequence.

This includes server-wide effects, intentionally absurd fake error messages, a final announcement, and an exclusive historical recognition.

---

# 🔄 Seasons

Olympus uses Seasons.

Season duration is currently:

```text
TBD
```

A new Season performs a hard gameplay reset.

Players retain only:

```text
VIP Ranks
Persistent Tags / Titles
```

Gameplay and economic progression resets.

The data architecture therefore explicitly separates:

```text
AccountData
```

from:

```text
SeasonData
```

---

# ⚙️ PrisonCore

PrisonCore is the primary server plugin.

Major domains include:

```text
bootstrap
player
economy

progression/
├── rank
├── playerprestige
└── milestones

pickaxe/
├── level
├── prestige
├── perks
├── enchants
└── mining

mine

crates/
├── keys
└── loot

rewards
vip
social
leaderboard
event
gui

display/
├── hologram
├── npc
└── particles

admin/
└── olympus

security
telemetry
transaction
persistence
config
api
common
```

---

# 🧠 Player Data

Online player state is represented through:

```text
PlayerProfile
```

and remains in RAM while the player is online.

Conceptually:

```text
PlayerProfile
├── AccountData
└── SeasonData
```

High-frequency gameplay operations must operate against memory rather than querying PostgreSQL for every action.

Persistence is handled asynchronously and through dirty tracking where appropriate.

Critical operations use immediate safe persistence.

---

# 🗄️ Database

Primary database:

```text
PostgreSQL
```

PostgreSQL stores persistent player and server data.

PrisonCore uses repositories to isolate gameplay logic from database implementation.

Gameplay modules must **not execute SQL directly**.

A connection pool must be used.

---

# 🔐 Transactions

Important economic operations use the centralized Transaction Engine.

Examples:

```text
Trades
Crate openings
Key transfers
Enchant purchases
Respec
Prestige
VIP changes
Administrative grants
Rare rewards
```

Important transactions receive unique IDs.

Mining micro-events are **not individually persisted**.

Mining and telemetry data are aggregated to avoid unnecessary database and disk usage.

---

# 🛡️ Security

PrisonCore contains economic and gameplay security protections.

Major systems include:

```text
TransactionGuard
ItemValidator
RateLimiter
AnomalyDetector
StaffAlertService
EmergencyModeService
```

Security incidents use severity levels:

```text
WATCH
WARNING
CRITICAL
```

PrisonCore may block clearly invalid operations but should not automatically ban players solely because of unusual economic behavior.

Staff review remains part of the security process.

---

# 📊 Telemetry

PrisonCore collects aggregated gameplay and economy metrics.

Examples:

```text
Blocks/min
Money/min
Tokens/min
Pickaxe XP/min
Keys/hour
Money created vs spent
Tokens created vs spent
Enchant performance
Progression times
Economy inflation
```

Telemetry must be inexpensive and aggregated.

Do not write a database record for every mined block.

---

# ⚖️ Dynamic Balance

Balance values should be data-driven whenever practical.

The Owner can manage supported balance parameters through:

```text
/olympus → Balance
```

Examples include:

* Enchant costs
* Proc chances
* Token generation
* Key probabilities
* Storm parameters
* Jackpot parameters
* Rank costs
* Prestige costs
* Multipliers
* Boosters
* Crate loot tables
* Daily rewards
* Mine reset thresholds

Balance changes should include:

```text
Validation
Confirmation
Before / After
Admin identity
Reason
Audit ID
Rollback when possible
```

Structural gameplay changes still require code changes.

---

# ⚡ `/olympus`

`/olympus` is the primary operational control center for the server.

It provides permission-aware administration for:

```text
Player Manager
Economy
Pickaxe
Mines
Crates / Keys
Events
Announcements
VIP
Leaderboards
Telemetry
Balance
Security
Logs
Warps
NPCs
Holograms
Daily Rewards
Server Setup
```

Access levels conceptually follow:

```text
Helper
Moderator
Admin
Owner / Developer
```

The Owner has full access.

Administrative GUI actions must call the same underlying services used by commands and console operations.

Business logic must not live inside GUI classes.

---

# 🎨 OlympusPack

OlympusPack is the custom server resource pack.

It provides the visual identity for Olympus Prison, including:

* Custom GUI assets
* Icons
* Fonts and glyphs
* Pickaxe visuals
* Crate models
* Custom models
* Particles and visual elements
* Olympus-themed interface assets

Players should not require client-side mods.

---

# 🖥️ Technical Stack

Current frozen target:

```text
Minecraft Java 26.2
Paper 26.2 Stable
Java 25

PrisonCore
OlympusPack

PostgreSQL
LuckPerms

External AntiCheat → TBD
```

The project intentionally avoids unnecessary plugin dependencies.

PrisonCore should own Olympus-specific gameplay.

---

# 🧵 Threading

Bukkit/Paper API operations that require the Minecraft main thread remain on the main thread.

Examples:

```text
Block modification
Inventories
Teleportation
Entities
Minecraft world operations
```

Operations suitable for asynchronous execution include:

```text
PostgreSQL
Telemetry processing
Leaderboard queries
Heavy calculations
Economy simulations
```

Unsafe Bukkit API calls must never be performed asynchronously.

---

# 🧪 Testing

PrisonCore should support:

### Unit Tests

For deterministic gameplay formulas and services.

### Economy Simulations

The Mining Engine must be sufficiently decoupled to simulate millions of mining operations without requiring actual Minecraft blocks.

Example:

```text
SIMULATE 10,000,000 BLOCKS
```

This allows objective balance analysis.

### Integration Tests

Especially for:

```text
Transactions
Crates
Trades
Anti-dupe
Persistence
Prestige
Security
```

---

# 📦 Versioning

PrisonCore uses semantic versioning.

```text
1.0.0
```

General convention:

```text
1.0.1 → bug fix
1.1.0 → compatible feature
2.0.0 → breaking architecture/data change
```

Database and configuration migrations should be versioned alongside PrisonCore.

---

# 🚨 Development Rules

Before implementing or modifying a gameplay system:

1. Read the relevant frozen specification.
2. Respect the approved architecture.
3. Do not silently redesign `LOCKED` mechanics.
4. Keep gameplay logic out of persistence implementations.
5. Keep database access behind repositories.
6. Keep economic mutations behind services.
7. Use the Transaction Engine for critical operations.
8. Avoid unnecessary synchronous database work.
9. Avoid unnecessary external plugin dependencies.
10. Preserve compatibility with telemetry and security.
11. Write testable code.
12. Prefer data-driven balance parameters.
13. Do not optimize by breaking architectural boundaries.

If an implementation requirement conflicts with a frozen specification:

> **STOP and report the conflict instead of silently changing the design.**

---

# 📍 Current Development Phase

```text
Olympus Prison V1.0
        ✅ FROZEN

PrisonCore Architecture V1
        ✅ FROZEN

PostgreSQL Schema V1
        ⏭ NEXT

PlayerProfile Data Model
        ⏭ NEXT

PrisonCore Project Skeleton
        ⏳

Core Implementation
        ⏳

OlympusPack
        ⏳

Testing / Balance
        ⏳

Production
        ⏳
```

---

# ⚡ Olympus Prison

**Build the systems first. Balance with data. Keep the architecture clean.**

The frozen specifications define what Olympus Prison is.

PrisonCore exists to implement them faithfully.

Yo pondría este archivo como:

`/README.md`

y justo después crearía **`AGENTS.md`**, porque ése será todavía más importante para Codex: ahí podemos darle reglas explícitas de qué puede modificar, qué debe consultar antes de programar y qué cosas **jamás debe cambiar por su cuenta**.
