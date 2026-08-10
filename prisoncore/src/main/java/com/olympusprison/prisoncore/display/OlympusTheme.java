package com.olympusprison.prisoncore.display;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.command.CommandSender;
import java.util.List;

public final class OlympusTheme {
    public static final TextColor GOLD = TextColor.color(0xF4C95D);
    public static final TextColor IVORY = TextColor.color(0xFFF3D6);
    public static final TextColor MARBLE = TextColor.color(0x72DDF7);
    public static final TextColor PURPLE = TextColor.color(0xB388FF);
    public static final TextColor SUCCESS = TextColor.color(0x63E6A5);
    public static final TextColor DANGER = TextColor.color(0xFF6B7A);
    public static final TextColor MUTED = TextColor.color(0xA8B2C1);
    public static final TextColor CYAN = MARBLE;
    private OlympusTheme() {}

    public static Component title(String text) {
        return Component.text("✦ ", MARBLE).append(Component.text("OLYMPUS", GOLD, TextDecoration.BOLD))
            .append(Component.text(" ✦", MARBLE))
            .append(Component.text("  │  ", NamedTextColor.DARK_GRAY))
            .append(Component.text(text, IVORY, TextDecoration.BOLD));
    }

    public static Component success(String text) { return prefix().append(Component.text("✓  " + text, SUCCESS)); }
    public static Component error(String text) { return prefix().append(Component.text("✕  " + text, DANGER)); }
    public static Component warning(String text) { return prefix().append(Component.text("⚠  " + text, GOLD)); }
    public static Component info(String text) { return prefix().append(Component.text(text, IVORY)); }

    public static void panel(CommandSender viewer, String title, List<Component> lines) {
        viewer.sendMessage(Component.empty());
        viewer.sendMessage(Component.text("╭───────────────  ", NamedTextColor.DARK_GRAY)
            .append(Component.text("✦", GOLD)).append(Component.text("  ───────────────╮", NamedTextColor.DARK_GRAY)));
        viewer.sendMessage(title(title));
        viewer.sendMessage(Component.empty());
        lines.forEach(line -> viewer.sendMessage(Component.text("  │  ", NamedTextColor.DARK_GRAY).append(line)));
        viewer.sendMessage(Component.text("╰────────────────────────────────╯", NamedTextColor.DARK_GRAY));
    }

    public static Component label(String label, String value) {
        return Component.text(label + "  ", MUTED).append(Component.text(value, IVORY));
    }

    public static Component progress(double fraction) {
        int filled = Math.max(0, Math.min(10, (int) Math.floor(fraction * 10)));
        TextComponent.Builder builder = Component.text();
        for (int i = 0; i < 10; i++) builder.append(Component.text("▮", i < filled ? CYAN : NamedTextColor.DARK_GRAY));
        builder.append(Component.text(" " + Math.min(100, Math.max(0, (int) Math.floor(fraction * 100))) + "%", MUTED));
        return builder.build();
    }

    private static Component prefix() {
        return Component.text("✦ ", MARBLE).append(Component.text("OLYMPUS", GOLD, TextDecoration.BOLD))
            .append(Component.text(" ✦", MARBLE))
            .append(Component.text(" │ ", NamedTextColor.DARK_GRAY));
    }
}
