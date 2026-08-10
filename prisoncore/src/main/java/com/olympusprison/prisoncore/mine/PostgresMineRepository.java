package com.olympusprison.prisoncore.mine;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public final class PostgresMineRepository implements MineRepository {
    private static final String SELECT_COLUMNS = """
        id,season_id,player_uuid,world_name,cell_x,cell_z,center_x,center_y,center_z,
        size_x,size_y,size_z,remaining_blocks,palette_key,theme_key,state,is_public
        """;
    private final DataSource dataSource;
    private final Executor executor;
    private final MineGrid grid;
    private final MineSizeCalculator sizes;

    public PostgresMineRepository(DataSource dataSource, Executor executor, MineGrid grid, MineSizeCalculator sizes) {
        this.dataSource = dataSource;
        this.executor = executor;
        this.grid = grid;
        this.sizes = sizes;
    }

    @Override
    public CompletableFuture<MineRegion> loadOrAllocate(long seasonId, UUID owner, int playerPrestige) {
        return CompletableFuture.supplyAsync(() -> loadOrAllocateBlocking(seasonId, owner, playerPrestige), executor);
    }

    @Override
    public CompletableFuture<Void> saveRuntimeState(MineRegion region) {
        return CompletableFuture.runAsync(() -> {
            try (Connection connection = dataSource.getConnection();
                 PreparedStatement statement = connection.prepareStatement("""
                     UPDATE mine_allocations SET size_x=?,size_y=?,size_z=?,total_blocks=?,
                       remaining_blocks=?,state=?,updated_at=now() WHERE id=?
                     """)) {
                statement.setInt(1, region.sizeX()); statement.setInt(2, region.sizeY());
                statement.setInt(3, region.sizeZ()); statement.setInt(4, region.totalBlocks());
                statement.setInt(5, region.remainingBlocks());
                statement.setString(6, region.state().name());
                statement.setLong(7, region.id());
                if (statement.executeUpdate() != 1) throw new IllegalStateException("Mine row disappeared: " + region.id());
                connection.commit();
            } catch (Exception exception) {
                throw new IllegalStateException("Could not save mine " + region.id(), exception);
            }
        }, executor);
    }

    private MineRegion loadOrAllocateBlocking(long seasonId, UUID owner, int prestige) {
        try (Connection connection = dataSource.getConnection()) {
            try {
                MineRegion existing = find(connection, seasonId, owner);
                if (existing != null) {
                    connection.commit();
                    return existing;
                }
                try (PreparedStatement lock = connection.prepareStatement(
                        "SELECT pg_advisory_xact_lock(hashtext('olympus_mine_allocator'))")) {
                    lock.execute();
                }
                existing = find(connection, seasonId, owner);
                if (existing != null) {
                    connection.commit();
                    return existing;
                }
                long nextIndex;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT COALESCE(MAX(cell_z::bigint * 1000 + cell_x), -1) + 1 FROM mine_allocations WHERE season_id=? AND world_name='mines_world'")) {
                    statement.setLong(1, seasonId);
                    try (ResultSet result = statement.executeQuery()) { result.next(); nextIndex = result.getLong(1); }
                }
                MineGrid.Cell cell = grid.cell(nextIndex);
                int size = sizes.sizeForPrestige(prestige);
                int total = size * size * size;
                String insert = """
                    INSERT INTO mine_allocations(season_id,player_uuid,world_name,cell_x,cell_z,center_x,center_y,center_z,
                      size_x,size_y,size_z,total_blocks,remaining_blocks,state)
                    VALUES (?,?,'mines_world',?,?,?,?,?,?,?,?,?,?,'ALLOCATED') RETURNING
                    """ + SELECT_COLUMNS;
                MineRegion created;
                try (PreparedStatement statement = connection.prepareStatement(insert)) {
                    statement.setLong(1, seasonId); statement.setObject(2, owner);
                    statement.setInt(3, cell.cellX()); statement.setInt(4, cell.cellZ());
                    statement.setInt(5, cell.centerX()); statement.setInt(6, cell.centerY()); statement.setInt(7, cell.centerZ());
                    statement.setInt(8, size); statement.setInt(9, size); statement.setInt(10, size);
                    statement.setInt(11, total); statement.setInt(12, total);
                    try (ResultSet result = statement.executeQuery()) { result.next(); created = map(result); }
                }
                connection.commit();
                return created;
            } catch (Exception exception) {
                connection.rollback();
                throw exception;
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Could not allocate mine for " + owner, exception);
        }
    }

    private MineRegion find(Connection connection, long seasonId, UUID owner) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT " + SELECT_COLUMNS + " FROM mine_allocations WHERE season_id=? AND player_uuid=?")) {
            statement.setLong(1, seasonId); statement.setObject(2, owner);
            try (ResultSet result = statement.executeQuery()) { return result.next() ? map(result) : null; }
        }
    }

    private MineRegion map(ResultSet result) throws Exception {
        return new MineRegion(result.getLong(1), result.getLong(2), result.getObject(3, UUID.class),
            result.getString(4), result.getInt(5), result.getInt(6), result.getInt(7), result.getInt(8),
            result.getInt(9), result.getInt(10), result.getInt(11), result.getInt(12), result.getInt(13),
            result.getString(14), result.getString(15), MineState.valueOf(result.getString(16)), result.getBoolean(17));
    }
}
