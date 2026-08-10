package com.olympusprison.prisoncore;

import com.olympusprison.prisoncore.bootstrap.PrisonCoreBootstrap;
import org.bukkit.plugin.java.JavaPlugin;

public final class PrisonCorePlugin extends JavaPlugin {
    private PrisonCoreBootstrap bootstrap;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        bootstrap = new PrisonCoreBootstrap(this);
        if (!bootstrap.start()) {
            getLogger().severe("PrisonCore could not reach a safe READY state. Disabling plugin.");
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        if (bootstrap != null) {
            bootstrap.stop();
        }
    }
}
