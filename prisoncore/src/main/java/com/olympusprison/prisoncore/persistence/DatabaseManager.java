package com.olympusprison.prisoncore.persistence;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.flywaydb.core.Flyway;

public final class DatabaseManager implements AutoCloseable {
    private final Logger logger;
    private final DatabaseSettings settings;
    private HikariDataSource dataSource;

    public DatabaseManager(Logger logger, DatabaseSettings settings) {
        this.logger = logger;
        this.settings = settings;
    }

    public boolean start() {
        HikariConfig config = new HikariConfig();
        config.setDriverClassName("org.postgresql.Driver");
        config.setJdbcUrl(settings.jdbcUrl());
        config.setUsername(settings.username());
        config.setPassword(settings.password());
        config.setMaximumPoolSize(settings.poolSize());
        config.setMinimumIdle(1);
        config.setConnectionTimeout(settings.connectionTimeoutMs());
        config.setPoolName("Olympus-PostgreSQL");
        config.setAutoCommit(false);

        try {
            dataSource = new HikariDataSource(config);
            try (Connection connection = dataSource.getConnection()) {
                if (!connection.isValid(2)) {
                    throw new IllegalStateException("PostgreSQL connection validation failed");
                }
            }

            Flyway.configure(DatabaseManager.class.getClassLoader())
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .validateMigrationNaming(true)
                .load()
                .migrate();
            return true;
        } catch (Exception exception) {
            logger.log(Level.WARNING, "PostgreSQL startup failed", exception);
            close();
            return false;
        }
    }

    public HikariDataSource dataSource() {
        if (dataSource == null) {
            throw new IllegalStateException("Database is not READY");
        }
        return dataSource;
    }

    @Override
    public void close() {
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
        }
    }
}
