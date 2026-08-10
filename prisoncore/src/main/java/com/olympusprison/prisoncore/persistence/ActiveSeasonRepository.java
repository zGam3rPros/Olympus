package com.olympusprison.prisoncore.persistence;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class ActiveSeasonRepository {
    private final DataSource dataSource;

    public ActiveSeasonRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public long ensureActive(String code, String displayName) {
        String sql = """
            INSERT INTO seasons (code, display_name, status, starts_at)
            VALUES (?, ?, 'ACTIVE', now())
            ON CONFLICT (code) DO UPDATE SET display_name = EXCLUDED.display_name
            RETURNING id
            """;
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, code);
            statement.setString(2, displayName);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("Active Season insert returned no id");
                }
                connection.commit();
                return result.getLong(1);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not prepare active Season " + code, exception);
        }
    }
}
