package com.olympusprison.prisoncore.persistence;

import org.bukkit.configuration.file.FileConfiguration;

public record DatabaseSettings(
    boolean required,
    String host,
    int port,
    String database,
    String username,
    String password,
    int poolSize,
    long connectionTimeoutMs
) {
    public static DatabaseSettings from(FileConfiguration config) {
        return new DatabaseSettings(
            config.getBoolean("database.required"),
            config.getString("database.host", "127.0.0.1"),
            config.getInt("database.port", 5432),
            config.getString("database.name", "olympus"),
            config.getString("database.username", "olympus"),
            config.getString("database.password", ""),
            config.getInt("database.pool-size", 6),
            config.getLong("database.connection-timeout-ms", 5000)
        );
    }

    public String jdbcUrl() {
        return "jdbc:postgresql://" + host + ":" + port + "/" + database;
    }
}
