package com.olympusprison.prisoncore.display;

import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.PlayerService;
import com.olympusprison.prisoncore.progression.rank.RankCatalog;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

public final class OlympusScoreboardService implements Listener {
    private static final String[] ENTRIES = {
        "§0", "§1", "§2", "§3", "§4", "§5", "§6", "§7",
        "§8", "§9", "§a", "§b", "§c", "§d", "§e"
    };
    private final JavaPlugin plugin;
    private final PlayerService profiles;
    private final RankCatalog ranks;
    private BukkitTask updateTask;

    public OlympusScoreboardService(JavaPlugin plugin, PlayerService profiles, RankCatalog ranks) {
        this.plugin = plugin;
        this.profiles = profiles;
        this.ranks = ranks;
    }

    public void start() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        updateTask = plugin.getServer().getScheduler().runTaskTimer(plugin, this::updateAll, 20L, 20L);
    }

    public void stop() {
        if (updateTask != null) updateTask.cancel();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> update(event.getPlayer()), 2L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        event.getPlayer().setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
    }

    private void updateAll() {
        for (Player player : Bukkit.getOnlinePlayers()) update(player);
    }

    private void update(Player player) {
        PlayerProfile profile = profiles.findOnline(player.getUniqueId()).orElse(null);
        if (profile == null) return;
        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective objective = board.registerNewObjective("olympus", Criteria.DUMMY,
            Component.text("✦ ", OlympusTheme.MARBLE)
                .append(Component.text("OLYMPUS", OlympusTheme.GOLD, TextDecoration.BOLD))
                .append(Component.text(" ✦", OlympusTheme.MARBLE)));
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        objective.numberFormat(NumberFormat.blank());

        List<Component> lines = lines(profile);
        for (int index = 0; index < lines.size(); index++) {
            Team team = board.registerNewTeam("line_" + index);
            team.addEntry(ENTRIES[index]);
            team.prefix(lines.get(index));
            objective.getScore(ENTRIES[index]).setScore(lines.size() - index);
        }
        player.setScoreboard(board);
    }

    private List<Component> lines(PlayerProfile profile) {
        var season = profile.seasonData();
        var rank = ranks.definition(season.rank());
        int percent = rank.isFinalRank() ? 100 : new BigDecimal(season.money())
            .multiply(BigDecimal.valueOf(100))
            .divide(new BigDecimal(rank.costToNext()), 0, RoundingMode.FLOOR)
            .min(BigDecimal.valueOf(100)).intValue();
        String destination = rank.isFinalRank() ? "PRESTIGIO" : String.valueOf((char) (season.rank() + 1));

        List<Component> lines = new ArrayList<>();
        lines.add(header("ESTADÍSTICAS"));
        lines.add(value("Dinero", "$" + NumberFormatter.compact(season.money())));
        lines.add(value("Tokens", NumberFormatter.compact(season.tokens())));
        lines.add(value("Rango", String.valueOf(season.rank())));
        lines.add(value("Prestigio", String.valueOf(season.playerPrestige())));
        lines.add(value("Bloques", NumberFormatter.compact(season.blocksMined())));
        lines.add(Component.empty());
        lines.add(header("PROGRESIÓN"));
        lines.add(value("Siguiente", destination + "  " + percent + "%"));
        lines.add(progress(percent));
        lines.add(Component.empty());
        lines.add(header("SERVIDOR"));
        lines.add(value("En línea", Bukkit.getOnlinePlayers().size() + "/" + Bukkit.getMaxPlayers()));
        lines.add(Component.empty());
        lines.add(Component.text("   ✦ OLYMPUS PRISON ✦", OlympusTheme.GOLD, TextDecoration.BOLD));
        return lines;
    }

    private static Component header(String text) {
        return Component.text("◆ ", OlympusTheme.GOLD)
            .append(Component.text(text, OlympusTheme.MARBLE, TextDecoration.BOLD));
    }

    private static Component value(String label, String value) {
        return Component.text("  " + label + "  ", OlympusTheme.IVORY)
            .append(Component.text(value, OlympusTheme.SUCCESS, TextDecoration.BOLD));
    }

    private static Component progress(int percent) {
        int filled = Math.min(10, Math.max(0, percent / 10));
        Component result = Component.text("  ");
        for (int index = 0; index < 10; index++) {
            result = result.append(Component.text("▰", index < filled ? OlympusTheme.GOLD : NamedTextColor.DARK_GRAY,
                TextDecoration.BOLD));
        }
        return result;
    }
}
