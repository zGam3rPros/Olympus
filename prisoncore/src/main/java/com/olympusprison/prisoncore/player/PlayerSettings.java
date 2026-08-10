package com.olympusprison.prisoncore.player;

public record PlayerSettings(
    boolean messagesEnabled,
    boolean tradesEnabled,
    boolean paymentsEnabled,
    boolean visitsEnabled
) {
    public static PlayerSettings defaults() {
        return new PlayerSettings(true, true, true, true);
    }
}
