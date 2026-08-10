package com.olympusprison.prisoncore.bootstrap;

import com.olympusprison.prisoncore.PrisonCorePlugin;
import com.olympusprison.prisoncore.persistence.DatabaseManager;
import com.olympusprison.prisoncore.economy.BalanceCommands;
import com.olympusprison.prisoncore.economy.EconomyService;
import com.olympusprison.prisoncore.economy.TokenService;
import com.olympusprison.prisoncore.persistence.DatabaseSettings;
import com.olympusprison.prisoncore.persistence.ActiveSeasonRepository;
import com.olympusprison.prisoncore.permissions.LuckPermsBootstrap;
import com.olympusprison.prisoncore.player.InMemoryPlayerRepository;
import com.olympusprison.prisoncore.player.PlayerConnectionListener;
import com.olympusprison.prisoncore.player.PlayerRepository;
import com.olympusprison.prisoncore.player.PlayerService;
import com.olympusprison.prisoncore.player.PostgresPlayerRepository;
import com.olympusprison.prisoncore.progression.rank.RankBalanceLoader;
import com.olympusprison.prisoncore.progression.rank.RankCatalog;
import com.olympusprison.prisoncore.progression.rank.RankCommands;
import com.olympusprison.prisoncore.progression.rank.RankService;
import com.olympusprison.prisoncore.transaction.InMemoryTransactionRepository;
import com.olympusprison.prisoncore.transaction.PostgresTransactionRepository;
import com.olympusprison.prisoncore.transaction.TransactionRepository;
import com.olympusprison.prisoncore.mining.MiningBalanceLoader;
import com.olympusprison.prisoncore.mining.MiningEngine;
import com.olympusprison.prisoncore.mining.MiningRewardProcessor;
import com.olympusprison.prisoncore.pickaxe.level.PickaxeExperienceService;
import com.olympusprison.prisoncore.pickaxe.PickaxeItemService;
import com.olympusprison.prisoncore.pickaxe.PickaxeMenuService;
import com.olympusprison.prisoncore.pickaxe.PickaxeListener;
import com.olympusprison.prisoncore.pickaxe.PickaxeCommands;
import com.olympusprison.prisoncore.pickaxe.enchant.PickaxeEnchantCatalog;
import com.olympusprison.prisoncore.pickaxe.enchant.PickaxeEnchantService;
import com.olympusprison.prisoncore.pickaxe.enchant.PickaxeEnchantMenuService;
import com.olympusprison.prisoncore.pickaxe.prestige.PickaxePrestigeService;
import com.olympusprison.prisoncore.pickaxe.prestige.PrestigePerkService;
import com.olympusprison.prisoncore.pickaxe.prestige.PickaxePrestigeMenuService;
import com.olympusprison.prisoncore.pickaxe.mining.PickaxeWorldEffectService;
import com.olympusprison.prisoncore.crates.keys.KeyService;
import com.olympusprison.prisoncore.pickaxe.mining.PickaxeProcStateService;
import com.olympusprison.prisoncore.mine.InMemoryMineRepository;
import com.olympusprison.prisoncore.mine.MineBalanceLoader;
import com.olympusprison.prisoncore.mine.MineRepository;
import com.olympusprison.prisoncore.mine.MineCommands;
import com.olympusprison.prisoncore.mine.MineService;
import com.olympusprison.prisoncore.mine.PostgresMineRepository;
import com.olympusprison.prisoncore.mine.MineGenerationService;
import com.olympusprison.prisoncore.mine.MineWorldService;
import com.olympusprison.prisoncore.mine.MineBlockListener;
import com.olympusprison.prisoncore.progression.playerprestige.PlayerPrestigeBalanceLoader;
import com.olympusprison.prisoncore.progression.playerprestige.PlayerPrestigeMultiplierCalculator;
import com.olympusprison.prisoncore.progression.playerprestige.PlayerPrestigeService;
import com.olympusprison.prisoncore.progression.playerprestige.PlayerPrestigeCommands;
import com.olympusprison.prisoncore.mine.MineMenuService;
import com.olympusprison.prisoncore.gui.OlympusMenuListener;
import com.olympusprison.prisoncore.display.OlympusChatListener;
import com.olympusprison.prisoncore.display.OlympusScoreboardService;
import com.olympusprison.prisoncore.display.OlympusTabService;
import com.olympusprison.prisoncore.vip.VipBalanceLoader;
import com.olympusprison.prisoncore.vip.VipService;
import net.luckperms.api.LuckPerms;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class PrisonCoreBootstrap {
    private final PrisonCorePlugin plugin;
    private final ServiceRegistry services = new ServiceRegistry();
    private final ExecutorService databaseExecutor = Executors.newVirtualThreadPerTaskExecutor();
    private DatabaseManager databaseManager;
    private OlympusScoreboardService scoreboardService;
    private OlympusTabService tabService;
    private PickaxeListener pickaxeListener;

    public PrisonCoreBootstrap(PrisonCorePlugin plugin) {
        this.plugin = plugin;
    }

    public boolean start() {
        try {
            validateConfiguration();
            new LuckPermsBootstrap(plugin.getServer().getServicesManager(), plugin.getLogger())
                .ensureBaselineGroups();
            DatabaseSettings settings = DatabaseSettings.from(plugin.getConfig());
            databaseManager = new DatabaseManager(plugin.getLogger(), settings);

            boolean databaseReady = databaseManager.start();
            if (!databaseReady && settings.required()) {
                return false;
            }

            PlayerRepository repository;
            TransactionRepository transactionRepository;
            MineBalanceLoader.LoadedMineBalance mineBalance = MineBalanceLoader.load(plugin);
            MineRepository mineRepository;
            long activeSeasonId = 1L;
            if (!databaseReady) {
                repository = new InMemoryPlayerRepository();
                transactionRepository = new InMemoryTransactionRepository();
                mineRepository = new InMemoryMineRepository(mineBalance.grid(), mineBalance.sizes());
                plugin.getLogger().warning(
                    "PostgreSQL is unavailable. Development-only in-memory profiles are active; no progress will persist."
                );
            } else {
                activeSeasonId = new ActiveSeasonRepository(databaseManager.dataSource()).ensureActive(
                    plugin.getConfig().getString("season.active-code", "development"),
                    plugin.getConfig().getString("season.display-name", "Development Season")
                );
                repository = new PostgresPlayerRepository(databaseManager.dataSource(), databaseExecutor);
                transactionRepository = new PostgresTransactionRepository(databaseManager.dataSource(), databaseExecutor);
                mineRepository = new PostgresMineRepository(databaseManager.dataSource(), databaseExecutor,
                    mineBalance.grid(), mineBalance.sizes());
                plugin.getLogger().info("Persistent player profiles are active for Season id " + activeSeasonId + ".");
            }

            PlayerService playerService = new PlayerService(repository, databaseExecutor, activeSeasonId);
            EconomyService economyService = new EconomyService();
            TokenService tokenService = new TokenService();
            KeyService keyService = new KeyService();
            MiningBalanceLoader.LoadedMiningBalance miningBalance = MiningBalanceLoader.load(plugin);
            MiningRewardProcessor miningRewards = new MiningRewardProcessor(
                economyService, tokenService, miningBalance.pickaxeExperience(), keyService);
            PickaxeItemService pickaxeItems = new PickaxeItemService(plugin, miningBalance.pickaxeExperience());
            PickaxeWorldEffectService pickaxeWorldEffects = new PickaxeWorldEffectService(plugin);
            PickaxeProcStateService pickaxeProcStates = new PickaxeProcStateService();
            PickaxeMenuService pickaxeMenus = new PickaxeMenuService(pickaxeItems, miningBalance.pickaxeExperience());
            PickaxeEnchantCatalog enchantCatalog = PickaxeEnchantCatalog.load(plugin);
            PickaxeEnchantService enchantService = new PickaxeEnchantService(tokenService);
            PickaxeEnchantMenuService enchantMenus = new PickaxeEnchantMenuService(playerService, enchantCatalog,
                enchantService, pickaxeItems);
            pickaxeMenus.setEnchantMenus(enchantMenus);
            PickaxePrestigeService pickaxePrestige = new PickaxePrestigeService();
            PrestigePerkService prestigePerks = new PrestigePerkService();
            PickaxePrestigeMenuService prestigeMenus = new PickaxePrestigeMenuService(playerService,
                pickaxePrestige, prestigePerks, pickaxeItems);
            pickaxeMenus.setPrestigeMenus(prestigeMenus);
            MineService mineService = new MineService(mineRepository, mineBalance.resetThresholdPercent());
            MineWorldService mineWorldService = new MineWorldService(plugin);
            mineWorldService.ensureWorld();
            MineGenerationService mineGenerationService = new MineGenerationService(plugin, mineWorldService,
                mineService, mineBalance.maximumBlocksPerTick());
            MineMenuService mineMenuService = new MineMenuService(plugin, mineService, mineGenerationService,
                mineWorldService);
            RankCatalog rankCatalog = RankBalanceLoader.load(plugin);
            var prestigeBalance = PlayerPrestigeBalanceLoader.load(plugin);
            PlayerPrestigeMultiplierCalculator prestigeMultiplier = prestigeBalance.multipliers();
            PlayerPrestigeService prestigeService = new PlayerPrestigeService(prestigeBalance.maximumPrestige(),
                prestigeBalance.costs(), prestigeMultiplier);
            RankService rankService = new RankService(rankCatalog, economyService);
            VipService vipService = VipBalanceLoader.load(plugin);
            services.register(PlayerRepository.class, repository);
            services.register(PlayerService.class, playerService);
            services.register(EconomyService.class, economyService);
            services.register(TokenService.class, tokenService);
            services.register(TransactionRepository.class, transactionRepository);
            services.register(MiningEngine.class, miningBalance.engine());
            services.register(PickaxeExperienceService.class, miningBalance.pickaxeExperience());
            services.register(MiningRewardProcessor.class, miningRewards);
            services.register(MineRepository.class, mineRepository);
            services.register(MineService.class, mineService);
            services.register(MineWorldService.class, mineWorldService);
            services.register(MineGenerationService.class, mineGenerationService);
            services.register(MineMenuService.class, mineMenuService);
            services.register(RankCatalog.class, rankCatalog);
            services.register(RankService.class, rankService);
            services.register(PlayerPrestigeMultiplierCalculator.class, prestigeMultiplier);
            services.register(PlayerPrestigeService.class, prestigeService);
            services.register(VipService.class, vipService);
            RankCommands.register(plugin, playerService, repository, transactionRepository, rankService);
            BalanceCommands.register(plugin, playerService);
            MineCommands.register(plugin, playerService, mineService, mineMenuService);
            PickaxeCommands.register(plugin, playerService, pickaxeItems, pickaxeMenus, enchantMenus);
            PlayerPrestigeCommands.register(plugin, playerService, repository, transactionRepository,
                prestigeService, mineService, mineGenerationService, mineBalance.sizes());

            plugin.getServer().getPluginManager().registerEvents(
                new PlayerConnectionListener(playerService, plugin), plugin
            );
            plugin.getServer().getPluginManager().registerEvents(
                new MineBlockListener(plugin, playerService, mineService, mineGenerationService,
                    miningBalance.engine(), miningRewards, rankCatalog, prestigeMultiplier, vipService,
                    pickaxeItems, pickaxeWorldEffects, pickaxeProcStates), plugin
            );
            plugin.getServer().getPluginManager().registerEvents(new OlympusMenuListener(), plugin);
            pickaxeListener = new PickaxeListener(plugin, playerService, pickaxeItems, pickaxeMenus);
            pickaxeListener.start();
            LuckPerms luckPerms = plugin.getServer().getServicesManager().load(LuckPerms.class);
            if (luckPerms == null) throw new IllegalStateException("LuckPerms API service disappeared during bootstrap");
            plugin.getServer().getPluginManager().registerEvents(
                new OlympusChatListener(playerService, vipService, luckPerms), plugin);
            scoreboardService = new OlympusScoreboardService(plugin, playerService, rankCatalog);
            scoreboardService.start();
            tabService = new OlympusTabService(plugin, playerService, vipService);
            tabService.start();

            plugin.getLogger().info("PrisonCore is READY in "
                + (plugin.getConfig().getBoolean("development-mode") ? "development" : "production")
                + " mode.");
            return true;
        } catch (Exception exception) {
            plugin.getLogger().log(java.util.logging.Level.SEVERE, "PrisonCore bootstrap failed", exception);
            return false;
        }
    }

    public void stop() {
        if (scoreboardService != null) scoreboardService.stop();
        if (tabService != null) tabService.stop();
        if (pickaxeListener != null) pickaxeListener.stop();
        PlayerService playerService = null;
        try {
            playerService = services.require(PlayerService.class);
        } catch (IllegalStateException ignored) {
            // Bootstrap may have failed before service registration.
        }
        if (playerService != null) {
            playerService.flushAll().join();
        }

        databaseExecutor.shutdown();
        try {
            if (!databaseExecutor.awaitTermination(10, TimeUnit.SECONDS)) {
                databaseExecutor.shutdownNow();
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            databaseExecutor.shutdownNow();
        }

        if (databaseManager != null) {
            databaseManager.close();
        }
    }

    private void validateConfiguration() {
        int configVersion = plugin.getConfig().getInt("config-version", -1);
        if (configVersion != 1) {
            throw new IllegalStateException("Unsupported config-version: " + configVersion);
        }
        if (plugin.getConfig().getBoolean("season.automatic-end")) {
            throw new IllegalStateException("Seasons are Owner-controlled and cannot end automatically.");
        }
    }
}
