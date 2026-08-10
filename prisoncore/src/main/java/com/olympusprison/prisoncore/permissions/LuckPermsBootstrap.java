package com.olympusprison.prisoncore.permissions;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletionException;
import java.util.logging.Logger;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.group.GroupManager;
import net.luckperms.api.node.Node;
import net.luckperms.api.node.types.InheritanceNode;
import net.luckperms.api.node.types.PermissionNode;
import net.luckperms.api.node.types.PrefixNode;
import org.bukkit.plugin.ServicesManager;

public final class LuckPermsBootstrap {
    private final ServicesManager servicesManager;
    private final Logger logger;

    public LuckPermsBootstrap(ServicesManager servicesManager, Logger logger) {
        this.servicesManager = servicesManager;
        this.logger = logger;
    }

    public void ensureBaselineGroups() {
        LuckPerms luckPerms = servicesManager.load(LuckPerms.class);
        if (luckPerms == null) {
            throw new IllegalStateException("LuckPerms API service is unavailable");
        }

        ensurePermissions(luckPerms, "default", List.of(
            "essentials.help", "essentials.list", "essentials.motd", "essentials.rules",
            "essentials.msg", "essentials.reply", "essentials.ignore", "essentials.mail",
            "essentials.mail.send", "essentials.tpa", "essentials.tpaccept", "essentials.tpdeny",
            "essentials.tpahere", "essentials.home", "essentials.sethome", "essentials.delhome",
            "essentials.homes", "essentials.spawn", "essentials.warp", "essentials.warp.list"
        ));

        ensureGroup(luckPerms, "helper", "default", "&8⟦ &b✦ GUÍA &8⟧&r ", 1100,
            List.of("olympus.staff.helper", "olympus.staff.profile", "olympus.staff.teleport",
                "essentials.fly", "essentials.tp", "essentials.tphere", "essentials.invsee",
                "essentials.seen", "essentials.seen.banreason"));
        ensureGroup(luckPerms, "moderator", "helper", "&8⟦ &a⚔ MOD &8⟧&r ", 1200,
            List.of("olympus.staff.moderator", "olympus.staff.chat", "olympus.staff.investigate",
                "essentials.kick", "essentials.mute", "essentials.mute.notify", "essentials.tempban",
                "essentials.ban", "essentials.unban", "essentials.jail", "essentials.togglejail",
                "essentials.socialspy", "essentials.vanish", "essentials.whois"));
        ensureGroup(luckPerms, "admin", "moderator", "&8⟦ &c♜ ADMIN &8⟧&r ", 1300,
            List.of("olympus.staff.admin", "olympus.admin.player", "olympus.admin.crates",
                "olympus.admin.events", "olympus.admin.vip.temporary", "olympus.admin.rollback",
                "essentials.gamemode", "essentials.gamemode.others", "essentials.give",
                "essentials.clearinventory", "essentials.clearinventory.others", "essentials.heal",
                "essentials.heal.others", "essentials.feed", "essentials.feed.others",
                "essentials.fly.others", "essentials.tp.others", "essentials.tphere",
                "essentials.setwarp", "essentials.delwarp", "essentials.setspawn",
                "minecraft.command.gamemode"));
        ensureGroup(luckPerms, "owner", "admin", "&8⟦ &6♛ OLYMPUS &8⟧&r ", 1400,
            List.of(
                "olympus.staff.owner",
                "olympus.admin.balance",
                "olympus.admin.emergency",
                "olympus.admin.season",
                "olympus.admin.rollback",
                "essentials.*",
                "minecraft.command.gamemode",
                "minecraft.command.give",
                "minecraft.command.teleport",
                "minecraft.command.time",
                "minecraft.command.weather",
                "luckperms.*"
            ));

        ensureGroup(luckPerms, "semi_dios", "default", "&8⟦ &d✧ SEMI-DIOS &8⟧&r ", 100,
            List.of("olympus.vip.semi_dios", "essentials.hat", "essentials.workbench",
                "essentials.sethome.multiple",
                "essentials.sethome.multiple.semi_dios"));
        ensureGroup(luckPerms, "poseidon", "semi_dios", "&8⟦ &3♆ POSEIDÓN &8⟧&r ", 200,
            List.of("olympus.vip.poseidon", "essentials.feed", "essentials.enderchest",
                "essentials.sethome.multiple",
                "essentials.sethome.multiple.poseidon"));
        ensureGroup(luckPerms, "hades", "poseidon", "&8⟦ &5♜ HADES &8⟧&r ", 300,
            List.of("olympus.vip.hades", "essentials.fly", "essentials.back", "essentials.back.ondeath",
                "essentials.sethome.multiple",
                "essentials.sethome.multiple.hades"));
        ensureGroup(luckPerms, "zeus", "hades", "&8⟦ &6⚡ ZEUS &8⟧&r ", 400,
            List.of("olympus.vip.zeus", "essentials.heal", "essentials.repair",
                "essentials.sethome.multiple",
                "essentials.repair.armor", "essentials.sethome.multiple.zeus"));
    }

    private void ensureGroup(
        LuckPerms luckPerms,
        String name,
        String parent,
        String prefix,
        int prefixPriority,
        List<String> permissions
    ) {
        GroupManager groups = luckPerms.getGroupManager();
        try {
            Optional<Group> existing = groups.loadGroup(name).join();
            Group group = existing.orElseGet(() -> groups.createAndLoadGroup(name).join());
            if (parent != null) {
                group.data().add(InheritanceNode.builder(parent).build());
            }
            group.data().clear(node -> node instanceof PrefixNode);
            group.data().add(PrefixNode.builder(prefix, prefixPriority).build());
            for (String permission : permissions) {
                Node node = PermissionNode.builder(permission).value(true).build();
                group.data().add(node);
            }
            groups.saveGroup(group).join();
            logger.info((existing.isPresent() ? "Updated" : "Created") + " LuckPerms baseline group: " + name);
        } catch (CompletionException exception) {
            throw new IllegalStateException("Could not create LuckPerms group " + name, exception);
        }
    }

    private void ensurePermissions(LuckPerms luckPerms, String groupName, List<String> permissions) {
        Group group = luckPerms.getGroupManager().loadGroup(groupName).join()
            .orElseThrow(() -> new IllegalStateException("Missing LuckPerms group " + groupName));
        for (String permission : permissions) {
            group.data().add(PermissionNode.builder(permission).value(true).build());
        }
        luckPerms.getGroupManager().saveGroup(group).join();
        logger.info("Updated LuckPerms permissions for group: " + groupName);
    }
}
