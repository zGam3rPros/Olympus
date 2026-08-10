# Olympus Prison — Codex Agent Instructions

## 1. Project Authority

This repository contains the implementation of **Olympus Prison**.

The project currently has two frozen specifications:

* `Olympus Prison V1.0`
* `PrisonCore Architecture V1`

These specifications are authoritative.

Before implementing or modifying a system, read the relevant project documentation located in:

```text
/docs
```

Important documents include:

```text
docs/Olympus_Prison_V1.0_Master_Specification.docx
docs/Olympus_PrisonCore_Architecture_V1_Frozen.docx
```

Do not silently modify decisions marked as `LOCKED`.

If an implementation request conflicts with a frozen specification, stop and clearly report the conflict.

Do not reinterpret the design simply because another implementation would be easier.

---

# 2. Technical Baseline

The current target stack is:

```text
Minecraft Java 26.2
Paper 26.2 Stable
Java 25

PrisonCore
OlympusPack

PostgreSQL
LuckPerms

External AntiCheat: TBD
```

Do not introduce additional external Minecraft plugins or runtime dependencies without explicit approval.

Prefer implementing Olympus-specific functionality inside PrisonCore.

---

# 3. Architecture

PrisonCore uses a modular domain architecture.

Expected major domains:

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

social/
├── chat
├── trade
├── payments
└── privacy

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

Do not collapse unrelated domains into generic `manager`, `utils`, `misc`, or similar packages.

---

# 4. Player State

Online players use an in-memory:

```text
PlayerProfile
```

The profile is conceptually divided into:

```text
PlayerProfile
├── AccountData
└── SeasonData
```

`AccountData` contains persistent account information such as:

* UUID
* VIP
* Persistent titles/tags
* Account settings

`SeasonData` contains season-resettable progression such as:

* Money
* Tokens
* Keys
* Rank
* Player Prestige
* Pickaxe
* Enchants
* Prestige Points
* Mine progression
* Statistics
* Tutorial progression

Do not query PostgreSQL for every gameplay operation.

High-frequency gameplay must operate against the in-memory profile.

---

# 5. Persistence

PostgreSQL is the primary persistent database.

Gameplay modules must never execute SQL directly.

Database access must be performed through repository interfaces.

Examples:

```text
PlayerRepository
SeasonRepository
TransactionRepository
MineRepository
TelemetryRepository
```

PostgreSQL implementations should remain behind those interfaces.

Use connection pooling.

Use asynchronous database operations where appropriate.

Do not call unsafe Bukkit/Paper APIs from asynchronous threads.

---

# 6. Dirty Tracking

Normal player progression should use dirty tracking.

Only changed sections of a player profile should require persistence.

High-frequency values should not cause a database write for every change.

Critical operations may require immediate persistence.

Examples include:

* Trades
* Crate openings
* Rare Keys
* Prestige
* Respec
* VIP changes
* Administrative grants
* Critical economic transactions

---

# 7. Economy Rules

Gameplay code must not directly modify economic balances.

Do not write code equivalent to:

```java
profile.setMoney(profile.getMoney().add(amount));
```

from arbitrary gameplay modules.

Economic changes must go through the appropriate service.

Examples:

```text
EconomyService
TokenService
KeyService
RewardService
```

These services are responsible for validation, telemetry, security, dirty state, and transaction handling.

---

# 8. Transaction Engine

Critical operations use the centralized Transaction Engine.

Important transactions receive unique IDs.

Examples:

```text
PLAYER_TRADE
CRATE_OPEN
KEY_TRANSFER
ENCHANT_PURCHASE
PLAYER_PRESTIGE
PICKAXE_RESPEC
VIP_CHANGE
ADMIN_GRANT
RARE_REWARD
```

Transactions must be designed to prevent double execution.

Prefer idempotent operations where applicable.

Do not create one persistent transaction per mined block.

---

# 9. Mining Architecture

Mining must follow the approved pipeline:

```text
Player breaks valid mine block
        ↓
Mine validation
        ↓
MiningEngine
        ↓
MiningResult
        ↓
MiningRewardProcessor
        ↓
Economy / Tokens / Pickaxe XP / Keys / Rewards
```

`MiningEngine` receives a:

```text
MiningContext
```

and returns a:

```text
MiningResult
```

The Mining Engine must not directly:

* Write to PostgreSQL
* Deposit Money
* Deposit Tokens
* Persist Keys
* Modify unrelated services
* Perform administrative actions

It calculates results.

`MiningRewardProcessor` distributes those results through the appropriate services.

---

# 10. Mining Simulation

Mining calculations must remain sufficiently independent from Minecraft world manipulation to allow offline simulation.

The project should eventually support simulations equivalent to:

```text
10,000,000 mined blocks
```

without physically creating and breaking ten million Minecraft blocks.

This simulation system will be used for economy balancing.

Do not tightly couple economic mining calculations to Bukkit `Block` objects when a domain representation can be used instead.

---

# 11. Pickaxe

The pickaxe system includes:

```text
Pickaxe Level
Pickaxe XP
Pickaxe Prestige
Prestige Points
Prestige Perks
Enchants
Mining Effects
```

The approved V1 enchant list contains:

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

Do not introduce additional enchants without explicit approval.

Do not silently change approved maximum levels, unlock requirements, interactions, or progression rules.

Balance values should be configuration-driven when practical.

---

# 12. Private Mines

Private mines exist inside a shared void world.

Do not create one Minecraft world per player.

Use a deterministic/grid-based mine allocation system.

Mine boundaries must be represented through a domain object such as:

```text
MineRegion
```

Mining effects must never affect blocks outside the player's valid mine region.

Mine resets must be processed safely and must not freeze the server by modifying hundreds of thousands of blocks in one tick.

Use batched or otherwise performance-safe world modification.

---

# 13. Crates and Keys

Crate rewards should be data-driven.

Approved crate hierarchy:

```text
Mortal
Hero
Demigod
Olympian
Zeus
```

Key acquisition source must be tracked when relevant.

Examples:

```text
MINING
KEY_STORM
EVENT
PLAYER_PRESTIGE
ADMIN
PURCHASE
TRADE
```

This distinction is important for statistics and leaderboards.

Do not count purchased or traded Keys as naturally "found" Keys.

---

# 14. Rewards

Reusable reward logic should use a shared reward representation such as:

```text
RewardBundle
```

Possible reward components include:

```text
Money
Tokens
Keys
Boosters
VIP
Items
Cosmetics
```

Avoid duplicating reward-delivery logic separately across Crates, Dailies, Milestones, Tutorial, and Events.

---

# 15. VIP

Approved VIP hierarchy:

```text
Semi-Dios
Poseidon
Hades
Zeus
```

LuckPerms handles permissions/groups.

PrisonCore controls Olympus-specific gameplay benefits.

VIP is designed around moderate P2Fast progression and quality-of-life.

Do not implement exclusive progression systems that make core gameplay inaccessible to free players.

---

# 16. Seasons

Olympus uses Seasons.

Season duration is indefinite. Seasons never close automatically; only the Owner
may deliberately close a Season after backups and confirmation.

New Seasons perform a hard gameplay/economy reset.

Players retain:

```text
VIP
Persistent Tags / Titles
```

Season-specific progression must remain isolated from permanent AccountData.

Design persistence so Season resets do not require dangerous manual deletion of permanent account information.

---

# 17. GUI Architecture

GUI classes must not contain core business logic.

A GUI button should call the same service that would be called by a command, console operation, or future interface.

Prefer reusable menu abstractions for:

* Navigation
* Buttons
* Pagination
* Locked states
* Confirmation
* Sounds
* Back
* Close
* Click protection

The GUI system must remain compatible with OlympusPack.

---

# 18. `/olympus`

`/olympus` is the central Staff and Owner administration interface.

Major sections include:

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

Administrative GUI actions must call domain services.

Do not duplicate administrative business logic inside menu classes.

Dangerous operations require appropriate confirmation and auditing.

---

# 19. Security

Security is cross-cutting.

Expected systems include:

```text
TransactionGuard
ItemValidator
RateLimiter
AnomalyDetector
StaffAlertService
EmergencyModeService
```

Economic anomalies should produce staff alerts using severity levels:

```text
WATCH
WARNING
CRITICAL
```

Do not automatically ban players solely because telemetry indicates abnormal economic behavior.

Clearly invalid transactions may be blocked.

Preserve evidence for staff review.

---

# 20. Anti-Dupe

Sensitive operations must be designed defensively.

Use techniques such as:

* Inventory locks
* Profile locks
* Revalidation before commit
* Atomic operations
* Idempotency
* Unique transaction IDs
* PersistentDataContainer validation for sensitive items

Trades must not permit partial commits.

Crate rewards must not execute twice because of reconnects, lag, double-clicks, or retries.

---

# 21. Telemetry

Telemetry must be aggregated.

Do not persist one telemetry event per mined block.

Collect inexpensive counters in memory and periodically aggregate/persist them.

Important metrics include:

```text
Blocks/min
Money/min
Tokens/min
Pickaxe XP/min
Keys/hour
Money sources/sinks
Token sources/sinks
Enchant performance
Progression times
Economy inflation
```

Telemetry must not materially impact mining performance.

---

# 22. Dynamic Balance

Balance values should be data-driven when practical.

`/olympus → Balance` will eventually allow Owner-controlled changes to supported values.

Examples:

```text
Enchant costs
Proc chances
Token generation
Key probabilities
Storm parameters
Jackpot parameters
Rank costs
Prestige costs
Multipliers
Boosters
Crate loot
Daily rewards
Mine reset thresholds
```

Changes should support:

```text
Validation
Confirmation
Before/After
Administrator identity
Reason
Audit ID
Rollback when practical
```

Do not make automatic economy balance changes without Owner approval.

Telemetry recommends; the Owner decides.

---

# 23. Leaderboards

Leaderboards should use cached results.

Do not query PostgreSQL every time a player looks at a hologram.

Expected V1 leaderboards:

```text
Player Prestige
Blocks Mined
Keys Found
```

Leaderboard refreshes should occur asynchronously where appropriate and update display state safely on the main thread.

---

# 24. Threading

Main thread:

* Bukkit/Paper world modifications
* Inventories
* Teleports
* Entities
* Required Minecraft API operations

Async:

* PostgreSQL
* Telemetry aggregation
* Leaderboard queries
* Heavy calculations
* Economy simulations

Never use unsafe Bukkit/Paper APIs asynchronously.

---

# 25. Configuration

Configuration should be separated by domain.

Expected structure may include:

```text
config/
├── server.yml
├── economy.yml
├── ranks.yml
├── prestige.yml
├── pickaxe.yml
├── enchants.yml
├── perks.yml
├── mines.yml
├── crates.yml
├── vip.yml
├── rewards.yml
├── security.yml
└── telemetry.yml
```

Configuration files must be versioned.

Example:

```yaml
config-version: 1
```

Breaking configuration changes require migrations.

The Owner should normally manage common balance values through `/olympus` rather than manually editing YAML.

---

# 26. Dependency Management

Avoid heavy frameworks unless explicitly approved.

Do not introduce Spring or similar frameworks for dependency injection.

Use lightweight constructor injection / service registration.

Dependencies between domains must remain explicit.

Avoid global static access patterns for core services when possible.

---

# 27. Code Quality

Prefer domain-specific names.

Avoid generic dumping-ground packages/classes such as:

```text
Utils
Manager
Misc
Stuff
Helper
```

unless the abstraction has a precise and justified responsibility.

Prefer:

```text
MineAllocationService
PrestigeCostCalculator
TransactionGuard
CrateLootRoller
```

over vague names.

Keep classes focused.

Keep dependencies explicit.

Favor composition over hidden global state.

---

# 28. Testing Requirements

Core mathematical/gameplay logic should be unit-testable without starting a Minecraft server.

Prioritize tests for:

```text
Economy formulas
Rank progression
Prestige calculations
Pickaxe XP
Enchant calculations
MiningResult
Crate probabilities
Transactions
Trades
Anti-dupe
Season isolation
```

Critical transaction systems require integration tests.

---

# 29. Performance

Olympus Prison may process extremely large numbers of mining actions.

Performance-sensitive code must avoid:

* Database queries per block
* Disk writes per block
* Excessive object allocation in hot paths
* Unnecessary Bukkit events
* Large synchronous loops
* Repeated expensive configuration parsing
* Rebuilding static data on every mining action

Prefer cached immutable definitions and lightweight runtime contexts.

Do not prematurely optimize code that is not on a hot path, but treat mining as a hot path from the beginning.

---

# 30. Change Policy

The following are frozen:

```text
Olympus Prison V1.0
PrisonCore Architecture V1
```

If requested work conflicts with a frozen decision:

1. Do not silently modify the design.
2. Identify the conflicting requirement.
3. Explain which frozen rule it conflicts with.
4. Ask for an explicit design revision if necessary.
5. Continue only after the conflict is resolved.

Balance values marked `BALANCE V1` may be tuned without redefining the underlying mechanic.

Items marked `TBD` may be implemented only after enough information exists to make the decision safely.

---

# 31. Current Development Priority

Current implementation order:

```text
1. PostgreSQL Schema V1
2. PlayerProfile Data Model
3. PrisonCore Project Skeleton
4. Persistence Foundation
5. Player Lifecycle
6. Economy / Tokens
7. Rank Progression
8. Mining Foundation
9. Private Mines
10. Pickaxe Progression
11. Enchants
12. Pickaxe Prestige / Perks
13. Player Prestige
14. Keys / Crates
15. Rewards / VIP
16. GUI
17. Leaderboards
18. Events
19. Social
20. Security
21. Telemetry / Balance
22. OlympusPack integration
23. Full integration testing
24. Balance testing
25. Production preparation
```

Do not skip foundational architecture merely to implement visible gameplay faster.

---

# 32. Final Rule

When choosing between:

```text
Fast but architecturally incorrect
```

and:

```text
Slightly slower but consistent with PrisonCore Architecture V1
```

choose the architecture.

When uncertain about an approved gameplay mechanic, consult the frozen specifications instead of inventing behavior.
