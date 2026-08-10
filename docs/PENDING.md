# Olympus deferred work register

These items are intentionally deferred, not forgotten. Placeholder configuration
must remain disabled and production behavior must not be invented until its gate
is satisfied.

| Area | Current development behavior | Gate for implementation |
|---|---|---|
| Crate loot | Crate hierarchy and storage only; no final reward table | Core economy, ranks and progression balanced |
| Daily rewards | Disabled | Core economy and reward bundle complete |
| Map and spawn | Temporary Paper world/spawn | Final world files and coordinates supplied/approved |
| OlympusPack | No required resource pack; GUI remains compatible | Art direction, assets and pack revision approved |
| Anticheat | Paper protections only | Owner selects and installs the external plugin |
| Sensitive items | Item trading disabled | Canonical serialization, signatures and validation policy approved |

Related approved constraints:

- Private Vault accepts supported items except the persistent Olympus pickaxe.
- Trades may contain Money, Tokens, Keys, approved items and temporary VIP.
- Seasons are indefinite and never close automatically.
- All provisional balance values live in versioned YAML and must be easy to edit.
