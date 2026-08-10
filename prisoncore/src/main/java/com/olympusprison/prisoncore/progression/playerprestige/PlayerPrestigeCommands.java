package com.olympusprison.prisoncore.progression.playerprestige;

import com.olympusprison.prisoncore.display.NumberFormatter;
import com.olympusprison.prisoncore.display.OlympusTheme;
import com.olympusprison.prisoncore.economy.BalanceChange;
import com.olympusprison.prisoncore.mine.MineGenerationService;
import com.olympusprison.prisoncore.mine.MineService;
import com.olympusprison.prisoncore.mine.MineSizeCalculator;
import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.PlayerRepository;
import com.olympusprison.prisoncore.player.PlayerService;
import com.olympusprison.prisoncore.transaction.TransactionRecord;
import com.olympusprison.prisoncore.transaction.TransactionRepository;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.math.BigInteger;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class PlayerPrestigeCommands {
    private PlayerPrestigeCommands() {}

    public static void register(JavaPlugin plugin, PlayerService players, PlayerRepository repository,
                                TransactionRepository transactions, PlayerPrestigeService prestige,
                                MineService mines, MineGenerationService generation, MineSizeCalculator sizes) {
        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
            event.registrar().register(Commands.literal("prestige")
                .requires(source -> source.getSender().hasPermission("olympus.player.prestige"))
                .executes(context -> show(context.getSource(), players, prestige))
                .then(Commands.literal("confirmar").executes(context -> execute(context.getSource(), players,
                    repository, transactions, prestige, mines, generation, sizes, plugin)))
                .then(Commands.literal("confirm").executes(context -> execute(context.getSource(), players,
                    repository, transactions, prestige, mines, generation, sizes, plugin))).build(),
                "Muestra o confirma tu Prestige de Olympus", List.of("prestigio")));
    }

    private static int show(CommandSourceStack source, PlayerService players, PlayerPrestigeService prestige) {
        PlayerProfile profile = profile(source, players);
        if (profile == null) return 0;
        var season = profile.seasonData();
        BigInteger cost = season.playerPrestige() >= prestige.maximumPrestige()
            ? BigInteger.ZERO : prestige.costForNext(profile);
        OlympusTheme.panel(source.getSender(), "PRESTIGE DEL JUGADOR", List.of(
            OlympusTheme.label("Prestige actual", "P" + season.playerPrestige()),
            OlympusTheme.label("Requisito", season.rank() == 'Z' ? "✓ Rango Z" : "Rango Z"),
            OlympusTheme.label("Dinero requerido", "$" + NumberFormatter.compact(cost)),
            Component.text("Reinicia: Rango y Money", OlympusTheme.DANGER),
            Component.text("Conserva: Pico, Tokens, Keys y estadísticas", OlympusTheme.SUCCESS),
            Component.text("Escribe /prestige confirmar para ascender.", OlympusTheme.MARBLE)
        ));
        return 1;
    }

    private static int execute(CommandSourceStack source, PlayerService players, PlayerRepository repository,
                               TransactionRepository transactions, PlayerPrestigeService prestige,
                               MineService mines, MineGenerationService generation, MineSizeCalculator sizes,
                               JavaPlugin plugin) {
        PlayerProfile profile = profile(source, players);
        if (profile == null) return 0;
        PlayerPrestigeResult result = prestige.prestige(profile);
        switch (result.status()) {
            case MAX_PRESTIGE -> source.getSender().sendMessage(OlympusTheme.warning("Ya alcanzaste P100."));
            case RANK_Z_REQUIRED -> source.getSender().sendMessage(OlympusTheme.error("Debes alcanzar el rango Z antes de prestigiar."));
            case INSUFFICIENT_FUNDS -> source.getSender().sendMessage(OlympusTheme.error(
                "Necesitas $" + NumberFormatter.compact(result.requiredMoney()) + " para prestigiar."));
            case SUCCESS -> complete(profile, result, repository, transactions, mines, generation, sizes, plugin,
                (Player) source.getSender());
        }
        return result.status() == PlayerPrestigeResult.Status.SUCCESS ? 1 : 0;
    }

    private static void complete(PlayerProfile profile, PlayerPrestigeResult result, PlayerRepository repository,
                                 TransactionRepository transactions, MineService mines,
                                 MineGenerationService generation, MineSizeCalculator sizes,
                                 JavaPlugin plugin, Player player) {
        BalanceChange reset = new BalanceChange(BalanceChange.Status.SUCCESS, BalanceChange.Resource.MONEY,
            result.moneyReset(), result.moneyReset().negate(), BigInteger.ZERO);
        TransactionRecord transaction = new TransactionRecord(UUID.randomUUID(), profile.seasonData().seasonId(),
            "PRESTIGE", profile.uuid(), profile.uuid(), "COMMAND_PRESTIGE_CONFIRM", reset);
        repository.save(profile).thenCompose(ignored -> transactions.commit(transaction)).whenComplete((ignored, error) -> {
            if (error != null) plugin.getLogger().log(Level.SEVERE, "Prestige persistence failed for " + profile.uuid(), error);
        });

        mines.findCached(profile.uuid()).ifPresent(region -> {
            int newSize = sizes.sizeForPrestige(result.currentPrestige());
            if (newSize > region.sizeX()) {
                var expanded = region.withCubicSize(newSize);
                mines.persist(expanded).thenCompose(ignored -> generation.prepare(expanded)).exceptionally(error -> {
                    plugin.getLogger().log(Level.SEVERE, "Prestige mine expansion failed for " + profile.uuid(), error);
                    return null;
                });
            }
        });
        Bukkit.broadcast(Component.text("✦ ", OlympusTheme.MARBLE)
            .append(Component.text(player.getName(), OlympusTheme.IVORY, net.kyori.adventure.text.format.TextDecoration.BOLD))
            .append(Component.text(" ascendió a ", OlympusTheme.MUTED))
            .append(Component.text("P" + result.currentPrestige(), OlympusTheme.PURPLE,
                net.kyori.adventure.text.format.TextDecoration.BOLD))
            .append(Component.text(" en el Olimpo.", OlympusTheme.MUTED)));
        OlympusTheme.panel(player, "PRESTIGE COMPLETADO", List.of(
            OlympusTheme.label("Nuevo Prestige", "P" + result.currentPrestige()),
            OlympusTheme.label("Rango reiniciado", "A"),
            OlympusTheme.label("Multiplicador Money", result.newMoneyMultiplier() + "x"),
            Component.text("Tu pico, Tokens, Keys y estadísticas se conservaron.", OlympusTheme.SUCCESS)
        ));
    }

    private static PlayerProfile profile(CommandSourceStack source, PlayerService players) {
        if (!(source.getSender() instanceof Player player)) {
            source.getSender().sendMessage(OlympusTheme.error("Este comando sólo puede usarlo un jugador."));
            return null;
        }
        PlayerProfile profile = players.findOnline(player.getUniqueId()).orElse(null);
        if (profile == null) player.sendMessage(OlympusTheme.error("Tu perfil todavía no está listo."));
        return profile;
    }
}
