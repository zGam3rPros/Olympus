BEGIN;

CREATE TABLE seasons (
    id                  bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code                varchar(64) NOT NULL UNIQUE,
    display_name        varchar(128) NOT NULL,
    status              varchar(16) NOT NULL CHECK (status IN ('PLANNED', 'ACTIVE', 'CLOSED', 'ARCHIVED')),
    starts_at           timestamptz,
    ends_at             timestamptz,
    created_at          timestamptz NOT NULL DEFAULT now(),
    CHECK (ends_at IS NULL OR starts_at IS NULL OR ends_at > starts_at)
);

CREATE UNIQUE INDEX uq_one_active_season ON seasons (status) WHERE status = 'ACTIVE';

CREATE TABLE player_accounts (
    player_uuid         uuid PRIMARY KEY,
    username            varchar(16) NOT NULL,
    username_normalized varchar(16) NOT NULL,
    vip_tier            varchar(16) NOT NULL DEFAULT 'NONE'
                        CHECK (vip_tier IN ('NONE', 'SEMI_DIOS', 'POSEIDON', 'HADES', 'ZEUS')),
    vip_expires_at      timestamptz,
    settings            jsonb NOT NULL DEFAULT '{}'::jsonb CHECK (jsonb_typeof(settings) = 'object'),
    created_at          timestamptz NOT NULL DEFAULT now(),
    last_seen_at        timestamptz NOT NULL DEFAULT now(),
    revision            bigint NOT NULL DEFAULT 0 CHECK (revision >= 0),
    CHECK (username_normalized = lower(username))
);

CREATE UNIQUE INDEX uq_player_username_normalized ON player_accounts (username_normalized);
CREATE INDEX ix_player_vip_expiration ON player_accounts (vip_expires_at)
    WHERE vip_expires_at IS NOT NULL AND vip_tier <> 'NONE';

CREATE TABLE player_titles (
    player_uuid         uuid NOT NULL REFERENCES player_accounts(player_uuid) ON DELETE CASCADE,
    title_key           varchar(64) NOT NULL,
    acquired_at         timestamptz NOT NULL DEFAULT now(),
    source              varchar(64) NOT NULL,
    metadata            jsonb NOT NULL DEFAULT '{}'::jsonb CHECK (jsonb_typeof(metadata) = 'object'),
    PRIMARY KEY (player_uuid, title_key)
);

CREATE TABLE player_ignores (
    player_uuid         uuid NOT NULL REFERENCES player_accounts(player_uuid) ON DELETE CASCADE,
    ignored_uuid        uuid NOT NULL REFERENCES player_accounts(player_uuid) ON DELETE CASCADE,
    created_at          timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (player_uuid, ignored_uuid),
    CHECK (player_uuid <> ignored_uuid)
);

CREATE TABLE season_players (
    season_id           bigint NOT NULL REFERENCES seasons(id) ON DELETE RESTRICT,
    player_uuid         uuid NOT NULL REFERENCES player_accounts(player_uuid) ON DELETE CASCADE,
    rank_letter         char(1) NOT NULL DEFAULT 'A' CHECK (rank_letter BETWEEN 'A' AND 'Z'),
    player_prestige     smallint NOT NULL DEFAULT 0 CHECK (player_prestige BETWEEN 0 AND 100),
    money               numeric(78, 0) NOT NULL DEFAULT 0 CHECK (money >= 0),
    tokens              numeric(78, 0) NOT NULL DEFAULT 0 CHECK (tokens >= 0),
    permanent_multiplier numeric(18, 6) NOT NULL DEFAULT 1 CHECK (permanent_multiplier >= 1),
    blocks_mined        numeric(78, 0) NOT NULL DEFAULT 0 CHECK (blocks_mined >= 0),
    keys_found          numeric(78, 0) NOT NULL DEFAULT 0 CHECK (keys_found >= 0),
    tutorial_step       smallint NOT NULL DEFAULT 0 CHECK (tutorial_step >= 0),
    tutorial_completed  boolean NOT NULL DEFAULT false,
    created_at          timestamptz NOT NULL DEFAULT now(),
    updated_at          timestamptz NOT NULL DEFAULT now(),
    revision            bigint NOT NULL DEFAULT 0 CHECK (revision >= 0),
    PRIMARY KEY (season_id, player_uuid)
);

CREATE INDEX ix_season_players_prestige ON season_players
    (season_id, player_prestige DESC, player_uuid);
CREATE INDEX ix_season_players_blocks ON season_players
    (season_id, blocks_mined DESC, player_uuid);
CREATE INDEX ix_season_players_keys_found ON season_players
    (season_id, keys_found DESC, player_uuid);

CREATE TABLE first_legends (
    season_id           bigint PRIMARY KEY REFERENCES seasons(id) ON DELETE RESTRICT,
    player_uuid         uuid NOT NULL REFERENCES player_accounts(player_uuid) ON DELETE RESTRICT,
    claimed_at          timestamptz NOT NULL DEFAULT now(),
    transaction_id      uuid NOT NULL UNIQUE
);

CREATE TABLE pickaxe_profiles (
    season_id           bigint NOT NULL,
    player_uuid         uuid NOT NULL,
    level               smallint NOT NULL DEFAULT 1 CHECK (level BETWEEN 1 AND 1000),
    xp                  numeric(78, 0) NOT NULL DEFAULT 0 CHECK (xp >= 0),
    prestige            smallint NOT NULL DEFAULT 0 CHECK (prestige BETWEEN 0 AND 10),
    prestige_points     smallint NOT NULL DEFAULT 0 CHECK (prestige_points BETWEEN 0 AND 10),
    selected_destructive_enchant varchar(16)
                        CHECK (selected_destructive_enchant IS NULL OR selected_destructive_enchant IN ('EXPLOSIVE', 'EXCAVATION')),
    blocks_mined        numeric(78, 0) NOT NULL DEFAULT 0 CHECK (blocks_mined >= 0),
    updated_at          timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (season_id, player_uuid),
    FOREIGN KEY (season_id, player_uuid)
        REFERENCES season_players(season_id, player_uuid) ON DELETE CASCADE
);

CREATE TABLE pickaxe_enchants (
    season_id           bigint NOT NULL,
    player_uuid         uuid NOT NULL,
    enchant_key         varchar(32) NOT NULL CHECK (enchant_key IN (
                            'EFFICIENCY', 'FORTUNE', 'TOKEN_FINDER', 'EXPLOSIVE',
                            'KEY_FINDER', 'TOKEN_GREED', 'LUCKY_MINING', 'EXCAVATION',
                            'LUCKY_BLOCK', 'MULTIPLIER', 'JACKHAMMER', 'TOKEN_STORM',
                            'KEY_STORM', 'JACKPOT')),
    level               integer NOT NULL DEFAULT 0 CHECK (level >= 0),
    updated_at          timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (season_id, player_uuid, enchant_key),
    FOREIGN KEY (season_id, player_uuid)
        REFERENCES pickaxe_profiles(season_id, player_uuid) ON DELETE CASCADE
);

CREATE TABLE pickaxe_perks (
    season_id           bigint NOT NULL,
    player_uuid         uuid NOT NULL,
    perk_key            varchar(32) NOT NULL CHECK (perk_key IN (
                            'TOKEN_MASTERY', 'KEY_HUNTER', 'OVERCLOCK', 'LUCK', 'DEVASTATION')),
    level               smallint NOT NULL DEFAULT 0 CHECK (level BETWEEN 0 AND 5),
    updated_at          timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (season_id, player_uuid, perk_key),
    FOREIGN KEY (season_id, player_uuid)
        REFERENCES pickaxe_profiles(season_id, player_uuid) ON DELETE CASCADE
);

CREATE TABLE key_wallets (
    season_id           bigint NOT NULL,
    player_uuid         uuid NOT NULL,
    crate_key           varchar(16) NOT NULL CHECK (crate_key IN ('MORTAL', 'HERO', 'DEMIGOD', 'OLYMPIAN', 'ZEUS')),
    balance             numeric(78, 0) NOT NULL DEFAULT 0 CHECK (balance >= 0),
    updated_at          timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (season_id, player_uuid, crate_key),
    FOREIGN KEY (season_id, player_uuid)
        REFERENCES season_players(season_id, player_uuid) ON DELETE CASCADE
);

CREATE TABLE mine_allocations (
    id                  bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    season_id           bigint NOT NULL,
    player_uuid         uuid NOT NULL,
    world_name          varchar(64) NOT NULL DEFAULT 'mines_world',
    cell_x              integer NOT NULL,
    cell_z              integer NOT NULL,
    center_x            integer NOT NULL,
    center_y            integer NOT NULL,
    center_z            integer NOT NULL,
    size_x              smallint NOT NULL CHECK (size_x BETWEEN 1 AND 75),
    size_y              smallint NOT NULL CHECK (size_y BETWEEN 1 AND 75),
    size_z              smallint NOT NULL CHECK (size_z BETWEEN 1 AND 75),
    total_blocks        integer NOT NULL CHECK (total_blocks > 0),
    remaining_blocks    integer NOT NULL CHECK (remaining_blocks BETWEEN 0 AND total_blocks),
    palette_key         varchar(64) NOT NULL DEFAULT 'DEFAULT',
    theme_key           varchar(64) NOT NULL DEFAULT 'DEFAULT',
    state               varchar(16) NOT NULL DEFAULT 'READY'
                        CHECK (state IN ('ALLOCATED', 'GENERATING', 'READY', 'RESETTING', 'DISABLED')),
    is_public           boolean NOT NULL DEFAULT false,
    created_at          timestamptz NOT NULL DEFAULT now(),
    updated_at          timestamptz NOT NULL DEFAULT now(),
    UNIQUE (season_id, player_uuid),
    UNIQUE (season_id, world_name, cell_x, cell_z),
    FOREIGN KEY (season_id, player_uuid)
        REFERENCES season_players(season_id, player_uuid) ON DELETE CASCADE
);

CREATE TABLE mine_access (
    mine_id             bigint NOT NULL REFERENCES mine_allocations(id) ON DELETE CASCADE,
    visitor_uuid        uuid NOT NULL REFERENCES player_accounts(player_uuid) ON DELETE CASCADE,
    granted_at          timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (mine_id, visitor_uuid)
);

CREATE TABLE player_boosters (
    id                  uuid PRIMARY KEY,
    season_id           bigint NOT NULL,
    player_uuid         uuid NOT NULL,
    booster_key         varchar(64) NOT NULL,
    multiplier          numeric(18, 6) NOT NULL CHECK (multiplier > 0),
    starts_at           timestamptz NOT NULL,
    ends_at             timestamptz NOT NULL,
    source              varchar(64) NOT NULL,
    metadata            jsonb NOT NULL DEFAULT '{}'::jsonb CHECK (jsonb_typeof(metadata) = 'object'),
    CHECK (ends_at > starts_at),
    FOREIGN KEY (season_id, player_uuid)
        REFERENCES season_players(season_id, player_uuid) ON DELETE CASCADE
);

CREATE INDEX ix_player_boosters_active ON player_boosters (season_id, player_uuid, ends_at);

CREATE TABLE private_vault_items (
    season_id           bigint NOT NULL,
    player_uuid         uuid NOT NULL,
    vault_no            smallint NOT NULL CHECK (vault_no > 0),
    slot_no             smallint NOT NULL CHECK (slot_no >= 0),
    item_snapshot       jsonb NOT NULL CHECK (jsonb_typeof(item_snapshot) = 'object'),
    item_fingerprint    varchar(128) NOT NULL,
    updated_at          timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (season_id, player_uuid, vault_no, slot_no),
    FOREIGN KEY (season_id, player_uuid)
        REFERENCES season_players(season_id, player_uuid) ON DELETE CASCADE
);

CREATE TABLE transactions (
    id                  uuid PRIMARY KEY,
    season_id           bigint REFERENCES seasons(id) ON DELETE RESTRICT,
    transaction_type    varchar(40) NOT NULL,
    status              varchar(16) NOT NULL CHECK (status IN ('PENDING', 'COMMITTED', 'REJECTED', 'ROLLED_BACK')),
    actor_uuid          uuid REFERENCES player_accounts(player_uuid) ON DELETE RESTRICT,
    subject_uuid        uuid REFERENCES player_accounts(player_uuid) ON DELETE RESTRICT,
    source              varchar(64) NOT NULL,
    idempotency_key     varchar(160),
    metadata            jsonb NOT NULL DEFAULT '{}'::jsonb CHECK (jsonb_typeof(metadata) = 'object'),
    created_at          timestamptz NOT NULL DEFAULT now(),
    committed_at        timestamptz,
    rollback_of         uuid REFERENCES transactions(id) ON DELETE RESTRICT,
    CHECK ((status = 'COMMITTED' AND committed_at IS NOT NULL) OR status <> 'COMMITTED')
);

CREATE UNIQUE INDEX uq_transaction_idempotency ON transactions (idempotency_key)
    WHERE idempotency_key IS NOT NULL;
CREATE INDEX ix_transactions_subject_time ON transactions (subject_uuid, created_at DESC);
CREATE INDEX ix_transactions_season_type_time ON transactions (season_id, transaction_type, created_at DESC);

ALTER TABLE first_legends
    ADD CONSTRAINT fk_first_legend_transaction
    FOREIGN KEY (transaction_id) REFERENCES transactions(id) ON DELETE RESTRICT;

CREATE TABLE transaction_legs (
    transaction_id      uuid NOT NULL REFERENCES transactions(id) ON DELETE RESTRICT,
    leg_no              smallint NOT NULL CHECK (leg_no > 0),
    player_uuid         uuid NOT NULL REFERENCES player_accounts(player_uuid) ON DELETE RESTRICT,
    resource_type       varchar(32) NOT NULL CHECK (resource_type IN (
                            'MONEY', 'TOKENS', 'MORTAL_KEY', 'HERO_KEY', 'DEMIGOD_KEY',
                            'OLYMPIAN_KEY', 'ZEUS_KEY', 'PICKAXE_XP', 'VIP')),
    before_value        numeric(78, 0),
    delta_value         numeric(78, 0),
    after_value         numeric(78, 0),
    metadata            jsonb NOT NULL DEFAULT '{}'::jsonb CHECK (jsonb_typeof(metadata) = 'object'),
    PRIMARY KEY (transaction_id, leg_no),
    CHECK (
        (resource_type = 'VIP' AND before_value IS NULL AND delta_value IS NULL AND after_value IS NULL)
        OR
        (resource_type <> 'VIP' AND before_value IS NOT NULL AND delta_value IS NOT NULL
         AND after_value IS NOT NULL AND after_value = before_value + delta_value AND after_value >= 0)
    )
);

CREATE TABLE trades (
    id                  uuid PRIMARY KEY,
    season_id           bigint NOT NULL REFERENCES seasons(id) ON DELETE RESTRICT,
    initiator_uuid      uuid NOT NULL REFERENCES player_accounts(player_uuid) ON DELETE RESTRICT,
    recipient_uuid      uuid NOT NULL REFERENCES player_accounts(player_uuid) ON DELETE RESTRICT,
    state               varchar(16) NOT NULL CHECK (state IN (
                            'CREATED', 'OFFERING', 'CONFIRMED', 'LOCKED', 'REVALIDATING', 'COMMITTED', 'CANCELLED')),
    transaction_id      uuid UNIQUE REFERENCES transactions(id) ON DELETE RESTRICT,
    created_at          timestamptz NOT NULL DEFAULT now(),
    updated_at          timestamptz NOT NULL DEFAULT now(),
    CHECK (initiator_uuid <> recipient_uuid),
    CHECK ((state = 'COMMITTED' AND transaction_id IS NOT NULL) OR state <> 'COMMITTED')
);

CREATE TABLE trade_assets (
    trade_id            uuid NOT NULL REFERENCES trades(id) ON DELETE CASCADE,
    owner_uuid          uuid NOT NULL REFERENCES player_accounts(player_uuid) ON DELETE RESTRICT,
    asset_no            smallint NOT NULL CHECK (asset_no > 0),
    asset_type          varchar(24) NOT NULL CHECK (asset_type IN ('TOKENS', 'KEY', 'ITEM')),
    asset_key           varchar(128),
    amount              numeric(78, 0) NOT NULL CHECK (amount > 0),
    item_snapshot       jsonb CHECK (item_snapshot IS NULL OR jsonb_typeof(item_snapshot) = 'object'),
    PRIMARY KEY (trade_id, owner_uuid, asset_no)
);

CREATE TABLE crate_openings (
    transaction_id      uuid PRIMARY KEY REFERENCES transactions(id) ON DELETE RESTRICT,
    season_id           bigint NOT NULL REFERENCES seasons(id) ON DELETE RESTRICT,
    player_uuid         uuid NOT NULL REFERENCES player_accounts(player_uuid) ON DELETE RESTRICT,
    crate_key           varchar(16) NOT NULL CHECK (crate_key IN ('MORTAL', 'HERO', 'DEMIGOD', 'OLYMPIAN', 'ZEUS')),
    key_source          varchar(24) NOT NULL CHECK (key_source IN (
                            'MINING', 'KEY_STORM', 'EVENT', 'PLAYER_PRESTIGE', 'ADMIN', 'PURCHASE', 'TRADE')),
    loot_revision       bigint NOT NULL CHECK (loot_revision > 0),
    reward_snapshot     jsonb NOT NULL CHECK (jsonb_typeof(reward_snapshot) = 'object'),
    opened_at           timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE security_incidents (
    id                  uuid PRIMARY KEY,
    season_id           bigint REFERENCES seasons(id) ON DELETE RESTRICT,
    player_uuid         uuid REFERENCES player_accounts(player_uuid) ON DELETE RESTRICT,
    severity            varchar(16) NOT NULL CHECK (severity IN ('WATCH', 'WARNING', 'CRITICAL')),
    incident_type       varchar(64) NOT NULL,
    evidence            jsonb NOT NULL CHECK (jsonb_typeof(evidence) = 'object'),
    status              varchar(16) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'REVIEWED', 'RESOLVED', 'DISMISSED')),
    created_at          timestamptz NOT NULL DEFAULT now(),
    resolved_at         timestamptz
);

CREATE TABLE security_incident_transactions (
    incident_id         uuid NOT NULL REFERENCES security_incidents(id) ON DELETE CASCADE,
    transaction_id      uuid NOT NULL REFERENCES transactions(id) ON DELETE RESTRICT,
    PRIMARY KEY (incident_id, transaction_id)
);

CREATE TABLE telemetry_buckets (
    season_id           bigint NOT NULL REFERENCES seasons(id) ON DELETE RESTRICT,
    bucket_start        timestamptz NOT NULL,
    bucket_seconds      integer NOT NULL CHECK (bucket_seconds BETWEEN 10 AND 86400),
    metric_key          varchar(64) NOT NULL,
    dimension_key       varchar(128) NOT NULL DEFAULT '',
    sample_count        bigint NOT NULL DEFAULT 0 CHECK (sample_count >= 0),
    metric_sum          numeric(78, 6) NOT NULL DEFAULT 0,
    metric_min          numeric(78, 6),
    metric_max          numeric(78, 6),
    metadata            jsonb NOT NULL DEFAULT '{}'::jsonb CHECK (jsonb_typeof(metadata) = 'object'),
    PRIMARY KEY (season_id, bucket_start, bucket_seconds, metric_key, dimension_key)
);

CREATE INDEX ix_telemetry_metric_time ON telemetry_buckets (metric_key, bucket_start DESC);

CREATE TABLE balance_revisions (
    id                  bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    domain_key          varchar(64) NOT NULL,
    revision            bigint NOT NULL CHECK (revision > 0),
    values_json         jsonb NOT NULL CHECK (jsonb_typeof(values_json) = 'object'),
    changed_by          uuid REFERENCES player_accounts(player_uuid) ON DELETE RESTRICT,
    reason              text NOT NULL,
    created_at          timestamptz NOT NULL DEFAULT now(),
    reverted_from_id    bigint REFERENCES balance_revisions(id) ON DELETE RESTRICT,
    UNIQUE (domain_key, revision)
);

CREATE TABLE admin_audit_log (
    id                  uuid PRIMARY KEY,
    season_id           bigint REFERENCES seasons(id) ON DELETE RESTRICT,
    actor_uuid          uuid REFERENCES player_accounts(player_uuid) ON DELETE RESTRICT,
    action_type         varchar(64) NOT NULL,
    target_type         varchar(64) NOT NULL,
    target_id           varchar(160),
    reason              text NOT NULL,
    before_state        jsonb,
    after_state         jsonb,
    transaction_id      uuid REFERENCES transactions(id) ON DELETE RESTRICT,
    created_at          timestamptz NOT NULL DEFAULT now(),
    CHECK (before_state IS NULL OR jsonb_typeof(before_state) IN ('object', 'array')),
    CHECK (after_state IS NULL OR jsonb_typeof(after_state) IN ('object', 'array'))
);

CREATE INDEX ix_admin_audit_time ON admin_audit_log (created_at DESC);
CREATE INDEX ix_security_incident_open ON security_incidents (severity, created_at DESC)
    WHERE status = 'OPEN';

COMMIT;
