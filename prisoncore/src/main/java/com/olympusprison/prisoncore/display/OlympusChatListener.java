package com.olympusprison.prisoncore.display;

import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.PlayerService;
import com.olympusprison.prisoncore.player.VipTier;
import com.olympusprison.prisoncore.vip.VipService;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.user.User;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public final class OlympusChatListener implements Listener {
    private final PlayerService profiles;
    private final VipService vip;
    private final LuckPerms luckPerms;

    public OlympusChatListener(PlayerService profiles, VipService vip, LuckPerms luckPerms) {
        this.profiles = profiles;
        this.vip = vip;
        this.luckPerms = luckPerms;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        PlayerProfile profile = profiles.findOnline(event.getPlayer().getUniqueId()).orElse(null);
        if (profile == null) return;
        Component progression = progressionBadge(profile);
        Component social = socialBadge(profile);
        NamedTextColor nameColor = nameColor(profile);
        Component prefix = social == null ? progression : progression
            .append(Component.text(" │ ", NamedTextColor.DARK_GRAY)).append(social);
        event.renderer((source, sourceDisplayName, message, viewer) -> prefix
            .append(Component.text(" │ ", NamedTextColor.DARK_GRAY))
            .append(Component.text(source.getName(), nameColor))
            .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
            .append(message.colorIfAbsent(NamedTextColor.WHITE)));
    }

    private Component progressionBadge(PlayerProfile profile) {
        int prestige = profile.seasonData().playerPrestige();
        if (prestige > 0) return tag("P" + prestige, OlympusTheme.PURPLE);
        return tag(String.valueOf(profile.seasonData().rank()), OlympusTheme.MARBLE);
    }

    private Component socialBadge(PlayerProfile profile) {
        User user = luckPerms.getUserManager().getUser(profile.uuid());
        if (has(user, "olympus.staff.owner")) return tag("♛ OLYMPUS", OlympusTheme.GOLD);
        if (has(user, "olympus.staff.admin")) return tag("♜ ADMIN", OlympusTheme.DANGER);
        if (has(user, "olympus.staff.moderator")) return tag("⚔ MOD", TextColor.color(0x57D68D));
        if (has(user, "olympus.staff.helper")) return tag("✦ GUÍA", OlympusTheme.MARBLE);
        return switch (vip.activeTier(profile.accountData(), permission -> has(user, permission))) {
            case ZEUS -> tag("⚡ ZEUS", OlympusTheme.GOLD);
            case HADES -> tag("♜ HADES", TextColor.color(0xA970FF));
            case POSEIDON -> tag("♆ POSEIDÓN", TextColor.color(0x35CBEF));
            case SEMI_DIOS -> tag("✧ SEMI-DIOS", TextColor.color(0xF39CFF));
            case NONE -> null;
        };
    }

    private NamedTextColor nameColor(PlayerProfile profile) {
        User user = luckPerms.getUserManager().getUser(profile.uuid());
        if (has(user, "olympus.staff.owner")
            || vip.activeTier(profile.accountData(), permission -> has(user, permission)) == VipTier.ZEUS) return NamedTextColor.GOLD;
        if (has(user, "olympus.staff.admin")) return NamedTextColor.RED;
        return NamedTextColor.WHITE;
    }

    private static boolean has(User user, String permission) {
        return user != null && user.getCachedData().getPermissionData().checkPermission(permission).asBoolean();
    }

    private static Component tag(String text, TextColor color) {
        return Component.text("⟦ ", NamedTextColor.DARK_GRAY)
            .append(Component.text(text, color, TextDecoration.BOLD))
            .append(Component.text(" ⟧", NamedTextColor.DARK_GRAY));
    }
}
