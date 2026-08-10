# Permission model V1

Gameplay rank A-Z is not a LuckPerms group. It is Season progression stored by
PrisonCore. LuckPerms groups are used for staff and VIP permissions.

## Staff groups

### Helper

- View a player's public profile and basic support diagnostics.
- Teleport to spawn or a player's mine for support.
- View non-sensitive help tickets and report suspicious behavior.
- Cannot modify balances, progression, inventories, punishments or configuration.

### Moderator

- Everything from Helper.
- View trade/crate transaction summaries and security alerts.
- Temporarily freeze trades or a player's economic actions during investigation.
- Manage chat moderation and mine visitors.
- Cannot grant currency/VIP, edit balance, roll back transactions or change server setup.

### Admin

- Everything from Moderator.
- Correct Money, Tokens, Keys, Rank, Prestige, Pickaxe and mine state with a reason.
- Manage crates, events, announcements, warps and temporary VIP.
- Preview rollback and execute approved player-level corrections.
- Cannot change LOCKED architecture, database migrations or grant Owner access.

### Owner

- Full `/olympus` access.
- Balance revisions, emergency mode, Season lifecycle, permanent VIP and server setup.
- LuckPerms administration and permission-group management.
- Database migrations and destructive operations remain console-only where practical.

## Initial permission nodes

- `olympus.player.*` - ordinary player commands.
- `olympus.staff.helper` - Helper tools.
- `olympus.staff.moderator` - Moderator tools.
- `olympus.staff.admin` - Admin tools.
- `olympus.staff.owner` - complete Olympus control.
- `olympus.admin.balance` - edit BALANCE V1 values.
- `olympus.admin.emergency` - freeze economy modules.
- `olympus.admin.season` - explicit Season lifecycle actions.
- `olympus.admin.rollback` - confirmed economic rollback.

Permissions are deny-by-default. Every sensitive action must also be audited by
PrisonCore; a permission check alone is not sufficient authorization evidence.

## VIP groups and provisional BALANCE V1

VIP groups inherit progressively: `semi_dios` -> `poseidon` -> `hades` -> `zeus`.
Their benefits are configured in `plugins/PrisonCore/balance/vip.yml` and can be
changed without recompiling PrisonCore.

| Group | Money | Tokens | Pickaxe XP | Private Vaults | Homes |
|---|---:|---:|---:|---:|---:|
| Semi-Dios | +5% | +2% | +2% | 2 | 2 |
| Poseidon | +10% | +5% | +5% | 3 | 3 |
| Hades | +15% | +8% | +8% | 4 | 4 |
| Zeus | +20% | +10% | +10% | 5 | 5 |

LuckPerms nodes are `olympus.vip.semi_dios`, `olympus.vip.poseidon`,
`olympus.vip.hades` and `olympus.vip.zeus`. Membership activates mining bonuses;
vault/home limits are reserved for their V1 modules. VIP never grants Key Find,
Prestige Points, Pickaxe Prestige or exclusive enchants.

## Chat identity

PrisonCore renders chat as `〔Rank or P#〕 〔VIP or Staff〕 Username » message`.
Staff takes visual priority over VIP. Players without VIP or staff simply omit the second tag.
The four VIP and four staff groups also receive matching LuckPerms meta prefixes
for compatibility with future tab-list, nametag or external chat integrations.

## EssentialsX command distribution

- `default`: help/list/rules, private messages, mail, TPA, one home, spawn and warps.
- `default`: `/prestige` and `/prestige confirmar` after reaching Rank Z and the required Money.
- `semi_dios`: `/hat`, `/workbench`, 2 homes.
- `poseidon`: previous benefits plus `/feed`, `/enderchest`, 3 homes.
- `hades`: previous benefits plus `/fly`, `/back`, 4 homes.
- `zeus`: previous benefits plus `/heal`, `/repair`, 5 homes.
- `helper`: player basics, `/fly`, support teleport, `/invsee` and `/seen`.
- `moderator`: Helper plus kick, mute, ban/tempban, jail, social spy and vanish.
- `admin`: Moderator plus gamemode, give, inventory correction, heal/feed others,
  teleport others and warp/spawn management.
- `owner`: Admin plus `essentials.*`, selected vanilla administration and LuckPerms.

Economy commands from EssentialsX are disabled because Money and transactions are
owned by PrisonCore. No staff group below Admin receives item spawning, gamemode or
economic administration.
