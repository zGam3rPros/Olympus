package com.olympusprison.prisoncore.mine;

import com.olympusprison.prisoncore.display.NumberFormatter;
import com.olympusprison.prisoncore.display.OlympusTheme;
import com.olympusprison.prisoncore.gui.MenuItems;
import com.olympusprison.prisoncore.gui.OlympusMenu;
import com.olympusprison.prisoncore.player.PlayerProfile;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.List;
import java.util.logging.Level;

public final class MineMenuService {
    private final JavaPlugin plugin;
    private final MineService mines;
    private final MineGenerationService generation;
    private final MineWorldService worlds;

    public MineMenuService(JavaPlugin plugin, MineService mines, MineGenerationService generation,
                           MineWorldService worlds) {
        this.plugin = plugin;
        this.mines = mines;
        this.generation = generation;
        this.worlds = worlds;
    }

    public void open(Player player, PlayerProfile profile) {
        OlympusMenu menu = baseMenu(player);
        menu.item(22, MenuItems.item(Material.CLOCK,
            Component.text("Cargando mina...", NamedTextColor.YELLOW),
            List.of(MenuItems.lore("Consultando tu región privada."))));
        player.openInventory(menu.getInventory());
        mines.loadOrAllocate(profile).whenComplete((mine, error) ->
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (error != null) {
                    plugin.getLogger().log(Level.SEVERE, "Mine menu load failed for " + profile.uuid(), error);
                    player.sendMessage(OlympusTheme.error("No se pudo cargar tu mina privada."));
                    player.closeInventory();
                } else if (player.getOpenInventory().getTopInventory().getHolder() == menu) {
                    render(menu, player, mine);
                }
            }));
    }

    private OlympusMenu baseMenu(Player player) {
        OlympusMenu menu = new OlympusMenu(6, Component.text("☁ OLYMPUS • MINA PRIVADA", OlympusTheme.GOLD));
        for (int slot = 0; slot < 54; slot++) menu.item(slot, MenuItems.filler(Material.BLACK_STAINED_GLASS_PANE));
        int[] accents = {0, 8, 45, 53};
        for (int slot : accents) menu.item(slot, MenuItems.filler(Material.YELLOW_STAINED_GLASS_PANE));
        int[] cyan = {1, 7, 46, 52};
        for (int slot : cyan) menu.item(slot, MenuItems.filler(Material.CYAN_STAINED_GLASS_PANE));

        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        head.editMeta(meta -> {
            ((SkullMeta) meta).setOwningPlayer(player);
            meta.displayName(Component.text(player.getName(), NamedTextColor.AQUA, TextDecoration.BOLD));
            meta.lore(List.of(MenuItems.lore("Mina privada de temporada")));
        });
        menu.item(4, head);
        menu.item(30, locked(Material.AMETHYST_SHARD, "Paletas", "Disponible cuando OlympusPack esté definido."));
        menu.item(32, locked(Material.OAK_DOOR, "Acceso y visitas", "Se añadirá con el sistema social."));
        menu.item(49, MenuItems.item(Material.BARRIER, Component.text("Cerrar", NamedTextColor.RED),
            List.of(MenuItems.lore("Haz clic para cerrar el menú."))))
            .action(49, (viewer, event) -> viewer.closeInventory());
        return menu;
    }

    private void render(OlympusMenu menu, Player player, MineRegion mine) {
        int percent = mine.totalBlocks() == 0 ? 0 : mine.remainingBlocks() * 100 / mine.totalBlocks();
        menu.item(22, MenuItems.item(Material.STONE,
            Component.text("Información de la mina", NamedTextColor.WHITE, TextDecoration.BOLD), List.of(
                MenuItems.lore("Tamaño: " + mine.sizeX() + " × " + mine.sizeY() + " × " + mine.sizeZ()),
                MenuItems.lore("Bloques: " + NumberFormatter.compact(java.math.BigInteger.valueOf(mine.remainingBlocks()))),
                MenuItems.lore("Restante: " + percent + "%"),
                MenuItems.lore("Reset automático: 15%"),
                Component.text("Estado: " + stateName(mine.state()), stateColor(mine.state())))));

        Material actionMaterial = mine.state() == MineState.READY ? Material.ENDER_PEARL : Material.DIAMOND_PICKAXE;
        String actionName = mine.state() == MineState.READY ? "Entrar a mi mina" : "Generar mi mina";
        menu.item(20, MenuItems.item(actionMaterial,
            Component.text(actionName, NamedTextColor.GREEN, TextDecoration.BOLD), List.of(
                MenuItems.lore(mine.state() == MineState.READY
                    ? "Teletranspórtate a tu plataforma privada."
                    : "La construcción se procesa sin congelar el servidor."),
                Component.text("▶ Clic para continuar", OlympusTheme.CYAN))))
            .action(20, (viewer, event) -> prepareAndTeleport(viewer, mine));

        menu.item(24, MenuItems.item(Material.GOLD_INGOT,
            Component.text("AutoSell activo", OlympusTheme.GOLD, TextDecoration.BOLD), List.of(
                MenuItems.lore("Los bloques no entran al inventario."),
                MenuItems.lore("Money y XP se entregan al instante."),
                Component.text("✓ Protección de límites activa", NamedTextColor.GREEN))));
    }

    private void prepareAndTeleport(Player player, MineRegion mine) {
        player.closeInventory();
        player.sendMessage(OlympusTheme.info(mine.state() == MineState.READY
            ? "Teletransportando a tu mina..." : "Generando tu mina por lotes..."));
        generation.prepare(mine).whenComplete((ready, error) ->
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (error != null) {
                    plugin.getLogger().log(Level.SEVERE, "Mine preparation failed for " + player.getUniqueId(), error);
                    player.sendMessage(OlympusTheme.error("No se pudo preparar tu mina."));
                    return;
                }
                Location spawn = new Location(worlds.ensureWorld(), ready.centerX() + 0.5,
                    ready.maxY() + 2, ready.minZ() - 2.5, 0, 10);
                player.teleportAsync(spawn);
                player.setAllowFlight(true);
                player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.7f, 1.2f);
                player.sendMessage(OlympusTheme.success("Mina lista. AutoSell está activo."));
            }));
    }

    private ItemStack locked(Material material, String name, String reason) {
        return MenuItems.item(material, Component.text(name, NamedTextColor.DARK_GRAY, TextDecoration.BOLD),
            List.of(MenuItems.lore(reason), Component.text("✖ Próximamente", NamedTextColor.RED)));
    }

    private String stateName(MineState state) {
        return switch (state) {
            case ALLOCATED -> "Reservada";
            case GENERATING -> "Generando";
            case READY -> "Lista";
            case RESETTING -> "Reiniciando";
            case DISABLED -> "Desactivada";
        };
    }

    private NamedTextColor stateColor(MineState state) {
        return state == MineState.READY ? NamedTextColor.GREEN
            : state == MineState.DISABLED ? NamedTextColor.RED : NamedTextColor.YELLOW;
    }
}
