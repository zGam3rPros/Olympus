package com.olympusprison.prisoncore.progression.rank;

import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.economy.BalanceChange;
import com.olympusprison.prisoncore.display.NumberFormatter;
import com.olympusprison.prisoncore.display.OlympusTheme;
import com.olympusprison.prisoncore.player.PlayerRepository;
import com.olympusprison.prisoncore.player.PlayerService;
import com.olympusprison.prisoncore.transaction.TransactionRecord;
import com.olympusprison.prisoncore.transaction.TransactionRepository;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.logging.Level;
import java.util.UUID;

public final class RankCommands {
    private RankCommands() {}

    public static void register(JavaPlugin plugin, PlayerService players, PlayerRepository repository,
                                TransactionRepository transactions, RankService ranks) {
        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar().register(Commands.literal("rank")
                .requires(source -> source.getSender().hasPermission("olympus.player.rank"))
                .executes(context -> show(context.getSource(), players, ranks)).build(),
                "Shows your Olympus Rank and next cost");
            event.registrar().register(Commands.literal("rankup")
                .requires(source -> source.getSender().hasPermission("olympus.player.rankup"))
                .executes(context -> advance(context.getSource(), players, repository, transactions, ranks, false, plugin)).build(),
                "Advances one Olympus Rank");
            event.registrar().register(Commands.literal("rankupmax")
                .requires(source -> source.getSender().hasPermission("olympus.player.rankup"))
                .executes(context -> advance(context.getSource(), players, repository, transactions, ranks, true, plugin)).build(),
                "Buys every affordable Olympus Rank");
        });
    }

    private static int show(CommandSourceStack source, PlayerService players, RankService ranks) {
        Player player = asPlayer(source);
        if (player == null) return 0;
        PlayerProfile profile = players.findOnline(player.getUniqueId()).orElse(null);
        if (profile == null) {
            player.sendMessage(OlympusTheme.error("Tu perfil todavía no está listo."));
            return 0;
        }
        RankDefinition rank = ranks.current(profile);
        double progress = rank.isFinalRank() ? 1.0 : profile.seasonData().money().doubleValue()
            / Math.max(1.0, rank.costToNext().doubleValue());
        OlympusTheme.panel(player, "PROGRESIÓN DE RANGO", java.util.List.of(
            OlympusTheme.label("Rango actual", String.valueOf(rank.letter())),
            OlympusTheme.label("Multiplicador", rank.saleMultiplier() + "x"),
            OlympusTheme.label(rank.isFinalRank() ? "Estado" : "Siguiente costo",
                rank.isFinalRank() ? "Rango máximo" : "$" + NumberFormatter.compact(rank.costToNext())),
            OlympusTheme.progress(progress),
            Component.text(rank.isFinalRank() ? "Prestige será tu siguiente paso."
                : "Usa /rankup o /rankupmax para avanzar.", OlympusTheme.MUTED)));
        return 1;
    }

    private static int advance(CommandSourceStack source, PlayerService players, PlayerRepository repository,
                               TransactionRepository transactions, RankService ranks,
                               boolean maximum, JavaPlugin plugin) {
        Player player = asPlayer(source);
        if (player == null) return 0;
        PlayerProfile profile = players.findOnline(player.getUniqueId()).orElse(null);
        if (profile == null) {
            player.sendMessage(OlympusTheme.error("Tu perfil todavía no está listo."));
            return 0;
        }
        RankUpResult result = maximum ? ranks.rankUpMax(profile) : ranks.rankUp(profile);
        switch (result.status()) {
            case ALREADY_MAX_RANK -> player.sendMessage(OlympusTheme.warning("Ya alcanzaste el rango Z."));
            case INSUFFICIENT_FUNDS -> player.sendMessage(OlympusTheme.error(
                "No tienes suficiente dinero para subir de rango."));
            case SUCCESS -> {
                player.sendMessage(OlympusTheme.success("Subiste de " + result.previousRank() + " a "
                    + result.currentRank() + " por $" + NumberFormatter.compact(result.spent()) + "."));
                BalanceChange leg = new BalanceChange(BalanceChange.Status.SUCCESS, BalanceChange.Resource.MONEY,
                    result.remainingMoney().add(result.spent()), result.spent().negate(), result.remainingMoney());
                TransactionRecord transaction = new TransactionRecord(UUID.randomUUID(),
                    profile.seasonData().seasonId(), "RANKUP", profile.uuid(), profile.uuid(),
                    maximum ? "COMMAND_RANKUPMAX" : "COMMAND_RANKUP", leg);
                repository.save(profile).thenCompose(ignored -> transactions.commit(transaction)).exceptionally(exception -> {
                    plugin.getLogger().log(Level.SEVERE,
                        "Immediate Rank transaction save failed for " + profile.uuid(), exception);
                    return null;
                });
            }
        }
        return result.status() == RankUpResult.Status.SUCCESS ? 1 : 0;
    }

    private static Player asPlayer(CommandSourceStack source) {
        if (source.getSender() instanceof Player player) return player;
        source.getSender().sendMessage(OlympusTheme.error("Este comando sólo puede usarlo un jugador."));
        return null;
    }
}
