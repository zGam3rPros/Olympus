package com.olympusprison.prisoncore.player;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public final class PostgresPlayerRepository implements PlayerRepository {
    private final DataSource dataSource;
    private final Executor executor;

    public PostgresPlayerRepository(DataSource dataSource, Executor executor) {
        this.dataSource = dataSource;
        this.executor = executor;
    }

    @Override
    public CompletableFuture<PlayerProfile> loadOrCreate(UUID uuid, String username, long seasonId) {
        return CompletableFuture.supplyAsync(() -> loadOrCreateBlocking(uuid, username, seasonId), executor);
    }

    @Override
    public CompletableFuture<Void> save(PlayerProfile profile) {
        Set<ProfileSection> dirty = profile.dirtySectionsSnapshot();
        if (dirty.isEmpty()) {
            return CompletableFuture.completedFuture(null);
        }
        return CompletableFuture.runAsync(() -> saveBlocking(profile), executor)
            .thenRun(() -> profile.markClean(dirty));
    }

    private PlayerProfile loadOrCreateBlocking(UUID uuid, String username, long seasonId) {
        try (Connection connection = dataSource.getConnection()) {
            try {
                upsertSkeleton(connection, uuid, username, seasonId);
                AccountData account = loadAccount(connection, uuid);
                SeasonData season = loadSeason(connection, uuid, seasonId);
                connection.commit();
                return new PlayerProfile(account, season);
            } catch (Exception exception) {
                connection.rollback();
                throw exception;
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Could not load player profile " + uuid, exception);
        }
    }

    private void upsertSkeleton(Connection connection, UUID uuid, String username, long seasonId) throws SQLException {
        try (PreparedStatement account = connection.prepareStatement("""
                INSERT INTO player_accounts (player_uuid, username, username_normalized)
                VALUES (?, ?, lower(?))
                ON CONFLICT (player_uuid) DO UPDATE SET username = EXCLUDED.username,
                    username_normalized = EXCLUDED.username_normalized, last_seen_at = now()
                """)) {
            account.setObject(1, uuid);
            account.setString(2, username);
            account.setString(3, username);
            account.executeUpdate();
        }
        try (PreparedStatement season = connection.prepareStatement("""
                INSERT INTO season_players (season_id, player_uuid) VALUES (?, ?)
                ON CONFLICT DO NOTHING
                """)) {
            season.setLong(1, seasonId);
            season.setObject(2, uuid);
            season.executeUpdate();
        }
        try (PreparedStatement pickaxe = connection.prepareStatement("""
                INSERT INTO pickaxe_profiles (season_id, player_uuid) VALUES (?, ?)
                ON CONFLICT DO NOTHING
                """)) {
            pickaxe.setLong(1, seasonId);
            pickaxe.setObject(2, uuid);
            pickaxe.executeUpdate();
        }
    }

    private AccountData loadAccount(Connection connection, UUID uuid) throws SQLException {
        String sql = """
            SELECT username, vip_tier, vip_expires_at,
                   COALESCE((settings->>'messagesEnabled')::boolean, true),
                   COALESCE((settings->>'tradesEnabled')::boolean, true),
                   COALESCE((settings->>'paymentsEnabled')::boolean, true),
                   COALESCE((settings->>'visitsEnabled')::boolean, true)
            FROM player_accounts WHERE player_uuid = ?
            """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, uuid);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new SQLException("Account row missing");
                Timestamp expiry = result.getTimestamp(3);
                PlayerSettings settings = new PlayerSettings(
                    result.getBoolean(4), result.getBoolean(5), result.getBoolean(6), result.getBoolean(7));
                return new AccountData(uuid, result.getString(1), VipTier.valueOf(result.getString(2)),
                    expiry == null ? null : expiry.toInstant(), loadTitles(connection, uuid), settings);
            }
        }
    }

    private Set<String> loadTitles(Connection connection, UUID uuid) throws SQLException {
        Set<String> titles = new HashSet<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT title_key FROM player_titles WHERE player_uuid = ?")) {
            statement.setObject(1, uuid);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) titles.add(result.getString(1));
            }
        }
        return titles;
    }

    private SeasonData loadSeason(Connection connection, UUID uuid, long seasonId) throws SQLException {
        String sql = """
            SELECT s.rank_letter, s.player_prestige, s.money, s.tokens, s.permanent_multiplier,
                   s.blocks_mined, s.keys_found, s.tutorial_step, s.tutorial_completed,
                   p.level, p.xp, p.prestige, p.prestige_points,
                   p.selected_destructive_enchant, p.blocks_mined, p.free_respec_available
            FROM season_players s JOIN pickaxe_profiles p USING (season_id, player_uuid)
            WHERE season_id = ? AND player_uuid = ?
            """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, seasonId);
            statement.setObject(2, uuid);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new SQLException("Season row missing");
                PickaxeData pickaxe = new PickaxeData(result.getInt(10), result.getBigDecimal(11).toBigIntegerExact(),
                    result.getInt(12), result.getInt(13), loadLevels(connection, "pickaxe_enchants", "enchant_key", uuid, seasonId),
                    loadLevels(connection, "pickaxe_perks", "perk_key", uuid, seasonId), result.getString(14),
                    result.getBigDecimal(15).toBigIntegerExact(), result.getBoolean(16));
                return new SeasonData(seasonId, result.getString(1).charAt(0), result.getInt(2),
                    result.getBigDecimal(3).toBigIntegerExact(), result.getBigDecimal(4).toBigIntegerExact(),
                    result.getBigDecimal(5), loadKeys(connection, uuid, seasonId), pickaxe,
                    result.getBigDecimal(6).toBigIntegerExact(), result.getBigDecimal(7).toBigIntegerExact(),
                    result.getInt(8), result.getBoolean(9));
            }
        }
    }

    private Map<String, Integer> loadLevels(Connection connection, String table, String keyColumn,
                                             UUID uuid, long seasonId) throws SQLException {
        Map<String, Integer> values = new HashMap<>();
        String sql = "SELECT " + keyColumn + ", level FROM " + table + " WHERE season_id = ? AND player_uuid = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, seasonId);
            statement.setObject(2, uuid);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) values.put(result.getString(1), result.getInt(2));
            }
        }
        return values;
    }

    private Map<String, BigInteger> loadKeys(Connection connection, UUID uuid, long seasonId) throws SQLException {
        Map<String, BigInteger> keys = new HashMap<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT crate_key, balance FROM key_wallets WHERE season_id = ? AND player_uuid = ?")) {
            statement.setLong(1, seasonId);
            statement.setObject(2, uuid);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) keys.put(result.getString(1), result.getBigDecimal(2).toBigIntegerExact());
            }
        }
        return keys;
    }

    private void saveBlocking(PlayerProfile profile) {
        try (Connection connection = dataSource.getConnection()) {
            try {
                saveAccount(connection, profile.accountData());
                saveSeason(connection, profile.uuid(), profile.seasonData());
                connection.commit();
            } catch (Exception exception) {
                connection.rollback();
                throw exception;
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Could not save player profile " + profile.uuid(), exception);
        }
    }

    private void saveAccount(Connection connection, AccountData data) throws SQLException {
        String sql = """
            UPDATE player_accounts SET username=?, username_normalized=lower(?), vip_tier=?, vip_expires_at=?,
              settings=jsonb_build_object('messagesEnabled',?,'tradesEnabled',?,'paymentsEnabled',?,'visitsEnabled',?),
              last_seen_at=now(), revision=revision+1 WHERE player_uuid=?
            """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, data.username()); statement.setString(2, data.username());
            statement.setString(3, data.vipTier().name());
            statement.setTimestamp(4, data.vipExpiresAt() == null ? null : Timestamp.from(data.vipExpiresAt()));
            statement.setBoolean(5, data.settings().messagesEnabled()); statement.setBoolean(6, data.settings().tradesEnabled());
            statement.setBoolean(7, data.settings().paymentsEnabled()); statement.setBoolean(8, data.settings().visitsEnabled());
            statement.setObject(9, data.uuid()); statement.executeUpdate();
        }
        replaceTitles(connection, data);
    }

    private void replaceTitles(Connection connection, AccountData data) throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement("DELETE FROM player_titles WHERE player_uuid=?")) {
            delete.setObject(1, data.uuid()); delete.executeUpdate();
        }
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO player_titles(player_uuid,title_key,source) VALUES (?,?,'PROFILE_SAVE')")) {
            for (String title : data.persistentTitles()) {
                insert.setObject(1, data.uuid()); insert.setString(2, title); insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    private void saveSeason(Connection connection, UUID uuid, SeasonData data) throws SQLException {
        String sql = """
            UPDATE season_players SET rank_letter=?, player_prestige=?, money=?, tokens=?, permanent_multiplier=?,
              blocks_mined=?, keys_found=?, tutorial_step=?, tutorial_completed=?, updated_at=now(), revision=revision+1
            WHERE season_id=? AND player_uuid=?
            """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, String.valueOf(data.rank())); statement.setInt(2, data.playerPrestige());
            statement.setBigDecimal(3, new BigDecimal(data.money())); statement.setBigDecimal(4, new BigDecimal(data.tokens()));
            statement.setBigDecimal(5, data.permanentMultiplier()); statement.setBigDecimal(6, new BigDecimal(data.blocksMined()));
            statement.setBigDecimal(7, new BigDecimal(data.keysFound())); statement.setInt(8, data.tutorialStep());
            statement.setBoolean(9, data.tutorialCompleted()); statement.setLong(10, data.seasonId());
            statement.setObject(11, uuid); statement.executeUpdate();
        }
        savePickaxe(connection, uuid, data);
        replaceKeys(connection, uuid, data);
    }

    private void savePickaxe(Connection connection, UUID uuid, SeasonData season) throws SQLException {
        PickaxeData data = season.pickaxe();
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE pickaxe_profiles SET level=?, xp=?, prestige=?, prestige_points=?,
                  selected_destructive_enchant=?, blocks_mined=?, updated_at=now()
                  , free_respec_available=?
                WHERE season_id=? AND player_uuid=?
                """)) {
            statement.setInt(1, data.level()); statement.setBigDecimal(2, new BigDecimal(data.xp()));
            statement.setInt(3, data.prestige()); statement.setInt(4, data.unspentPrestigePoints());
            statement.setString(5, data.selectedDestructiveEnchant());
            statement.setBigDecimal(6, new BigDecimal(data.blocksMined()));
            statement.setBoolean(7, data.freeRespecAvailable());
            statement.setLong(8, season.seasonId()); statement.setObject(9, uuid); statement.executeUpdate();
        }
        replaceLevels(connection, "pickaxe_enchants", "enchant_key", uuid, season.seasonId(), data.enchants());
        replaceLevels(connection, "pickaxe_perks", "perk_key", uuid, season.seasonId(), data.perks());
    }

    private void replaceLevels(Connection connection, String table, String keyColumn, UUID uuid, long seasonId,
                               Map<String, Integer> values) throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement(
                "DELETE FROM " + table + " WHERE season_id=? AND player_uuid=?")) {
            delete.setLong(1, seasonId); delete.setObject(2, uuid); delete.executeUpdate();
        }
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO " + table + "(season_id,player_uuid," + keyColumn + ",level) VALUES (?,?,?,?)")) {
            for (Map.Entry<String, Integer> entry : values.entrySet()) {
                insert.setLong(1, seasonId); insert.setObject(2, uuid); insert.setString(3, entry.getKey());
                insert.setInt(4, entry.getValue()); insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    private void replaceKeys(Connection connection, UUID uuid, SeasonData data) throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement(
                "DELETE FROM key_wallets WHERE season_id=? AND player_uuid=?")) {
            delete.setLong(1, data.seasonId()); delete.setObject(2, uuid); delete.executeUpdate();
        }
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO key_wallets(season_id,player_uuid,crate_key,balance) VALUES (?,?,?,?)")) {
            for (Map.Entry<String, BigInteger> entry : data.keys().entrySet()) {
                insert.setLong(1, data.seasonId()); insert.setObject(2, uuid); insert.setString(3, entry.getKey());
                insert.setBigDecimal(4, new BigDecimal(entry.getValue())); insert.addBatch();
            }
            insert.executeBatch();
        }
    }
}
