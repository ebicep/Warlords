package com.ebicep.warlords.permissions;

import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.database.DatabaseManager;
import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.featureflags.FeatureFlags;
import com.ebicep.warlords.honorifics.HonorificManager;
import com.ebicep.warlords.honorifics.HonorificProfile;
import com.ebicep.warlords.player.general.CustomScoreboard;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.supporter.SupporterCelebration;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.event.user.UserDataRecalculateEvent;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.Node;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.bukkit.scheduler.BukkitRunnable;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import static com.ebicep.warlords.util.chat.ChatChannels.CHAT_ARROW;
import static com.ebicep.warlords.util.chat.ChatChannels.DEBUG;

public enum Permissions {

    ADMIN("ADMIN", NamedTextColor.DARK_AQUA, "group.administrator"),
    COORDINATOR("HGS", NamedTextColor.BLUE, "group.coordinator"),
    CONTENT_CREATOR("CT", NamedTextColor.LIGHT_PURPLE, "group.contentcreator"),
    BUILDER("BUILDER", NamedTextColor.DARK_GREEN, "group.builder"),
    GAME_STARTER("GS", NamedTextColor.YELLOW, "group.gamestarter"),
    SUPPORTER("S", NamedTextColor.GOLD, "group.supporter"),
    STREAMER("", NamedTextColor.AQUA, "group.streamer"),
    DEFAULT("", NamedTextColor.AQUA, "group.default");

    public static final String LEGACY_PATREON_PERMISSION = "group.patreon";
    public static final String TEBEX_SUPPORTER_PERMISSION_PREFIX = "warlords.supporter.";
    public static final Permissions[] VALUES = values();

    private static final int INITIAL_DELAY_TICKS = 60;
    private static final int RETRY_DELAY_TICKS = 20;
    private static final int MAX_ATTEMPTS = 10;

    public static void listenToNewPatreons(UserDataRecalculateEvent event) {
        schedulePermissionSync(event.getUser().getUniqueId(), INITIAL_DELAY_TICKS, 0);
    }

    public static void syncPermissionsToDatabase(Player player) {
        List<String> permissions = player.getEffectivePermissions().stream()
                .map(PermissionAttachmentInfo::getPermission)
                .collect(Collectors.toList());
        syncPermissionsToDatabase(player.getUniqueId(), permissions);
    }

    public static void syncPermissionsToDatabase(UUID uuid, List<String> permissions) {
        List<String> normalized = normalizePermissions(permissions);
        boolean nowSupporter = isSupporterPermissionList(normalized);
        for (PlayersCollections activeCollection : PlayersCollections.ACTIVE_COLLECTIONS) {
            DatabasePlayer databasePlayer = DatabaseManager.getPlayer(uuid, activeCollection);
            if (activeCollection == PlayersCollections.LIFETIME) {
                SupporterCelebration.onPermissionsSynced(uuid, databasePlayer, isSupporter(databasePlayer), nowSupporter);
            }
            databasePlayer.setPermissions(normalized);
            DatabaseManager.queueUpdatePlayerAsync(databasePlayer, activeCollection);
        }
    }

    private static void schedulePermissionSync(UUID uuid, long delayTicks, int attempt) {
        new BukkitRunnable() {
            @Override
            public void run() {
                if (Bukkit.getPlayer(uuid) == null && !DatabaseManager.inCache(uuid, PlayersCollections.LIFETIME)) {
                    return;
                }
                if (!allCollectionsCached(uuid)) {
                    if (attempt < MAX_ATTEMPTS) {
                        schedulePermissionSync(uuid, RETRY_DELAY_TICKS, attempt + 1);
                    }
                    return;
                }
                User user = getLuckPermsUser(uuid);
                if (user == null) {
                    return;
                }
                List<String> permissions = permissionsFromUser(user);
                syncPermissionsToDatabase(uuid, permissions);
                boolean hasSupporter = isSupporterPermissionList(permissions);
                validateHonorificSupporterAccess(uuid, hasSupporter);
                validateMountSupporterAccess(uuid, hasSupporter);
                CustomScoreboard.updateLobbyPlayerNames();
            }
        }.runTaskLater(Warlords.getInstance(), delayTicks);
    }

    private static boolean allCollectionsCached(UUID uuid) {
        for (PlayersCollections collection : PlayersCollections.ACTIVE_COLLECTIONS) {
            if (!DatabaseManager.inCache(uuid, collection)) {
                return false;
            }
        }
        return true;
    }

    @Nullable
    private static User getLuckPermsUser(UUID uuid) {
        try {
            LuckPerms api = LuckPermsProvider.get();
            return api.getUserManager().getUser(uuid);
        } catch (IllegalStateException e) {
            return null;
        }
    }

    private static List<String> permissionsFromUser(User user) {
        return user.getNodes().stream().map(Node::getKey).collect(Collectors.toList());
    }

    private static List<String> normalizePermissions(List<String> permissions) {
        List<String> normalized = new ArrayList<>(permissions);
        normalized.remove("group.default");
        if (isSupporterPermissionList(normalized) && !normalized.contains(LEGACY_PATREON_PERMISSION)) {
            normalized.add(LEGACY_PATREON_PERMISSION);
        }
        return normalized;
    }

    public static Component getPrefixWithColor(Player player, boolean includeName) {
        validateHonorificSupporterAccess(player.getUniqueId(), isSupporter(player));
        validateMountSupporterAccess(player.getUniqueId(), isSupporter(player));
        return createPlayerPrefix(getPermission(player), player.getUniqueId(), includeName ? player.getName() : "", includeName);
    }

    public static Component getPrefixWithColor(UUID uuid, boolean includeName) {
        DatabasePlayer databasePlayer = DatabaseManager.getPlayer(uuid);
        validateHonorificSupporterAccess(uuid, isSupporter(databasePlayer));
        validateMountSupporterAccess(uuid, isSupporter(databasePlayer));
        return createPlayerPrefix(getPermission(databasePlayer), uuid, includeName ? databasePlayer.getName() : "", includeName);
    }

    private static Component createPlayerPrefix(Permissions permission, UUID uuid, String name, boolean includeName) {
        Component component = Component.empty().color(permission.prefixColor);
        if (FeatureFlags.isFeatureEnabled(FeatureFlags.HONORIFICS_DISPLAY, null)) {
            component = component.append(HonorificManager.getHonorificComponent(uuid));
        }
        if (permission != DEFAULT && !permission.prefix.isEmpty()) {
            component = component.append(Component.text("[" + permission.prefix + "] ", permission.prefixColor));
        }
        if (includeName) {
            component = component.append(Component.text(name, permission.prefixColor));
        }
        return component;
    }

    public static Permissions getPermission(Player player) {
        for (Permissions value : VALUES) {
            if (value == SUPPORTER ? isSupporter(player) : player.hasPermission(value.permission)) {
                return value;
            }
        }
        return DEFAULT;
    }

    private static Permissions getPermission(DatabasePlayer databasePlayer) {
        for (Permissions value : VALUES) {
            if (value == SUPPORTER ? isSupporter(databasePlayer) : databasePlayer.getPermissions().contains(value.permission)) {
                return value;
            }
        }
        return DEFAULT;
    }

    public static NamedTextColor getColor(Player player) {
        return getPermission(player).prefixColor;
    }

    public static NamedTextColor getColor(DatabasePlayer databasePlayer) {
        return getPermission(databasePlayer).prefixColor;
    }

    /**
     * The name color for a player's stored permissions, for players who aren't online or loaded.
     */
    public static NamedTextColor getColor(List<String> permissions) {
        for (Permissions value : VALUES) {
            if (value == SUPPORTER ? isSupporterPermissionList(permissions) : permissions.contains(value.permission)) {
                return value.prefixColor;
            }
        }
        return DEFAULT.prefixColor;
    }

    public static boolean isAdmin(Player player) {
        return player.hasPermission(ADMIN.permission);
    }

    public static boolean isCoordinator(Player player) {
        return player.hasPermission(COORDINATOR.permission);
    }

    public static boolean isContentCreator(Player player) {
        return player.hasPermission(CONTENT_CREATOR.permission);
    }

    public static boolean isStreamer(Player player) {
        return player.hasPermission(STREAMER.permission);
    }

    public static boolean isGameStarter(Player player) {
        return player.hasPermission(GAME_STARTER.permission);
    }

    public static boolean isSupporter(Player player) {
        if (player.hasPermission(SUPPORTER.permission)
                || player.hasPermission(LEGACY_PATREON_PERMISSION)
                || player.hasPermission(CONTENT_CREATOR.permission)) {
            return true;
        }
        return player.getEffectivePermissions().stream()
                .anyMatch(permission -> permission.getValue()
                        && permission.getPermission().startsWith(TEBEX_SUPPORTER_PERMISSION_PREFIX));
    }

    public static boolean isSupporter(DatabasePlayer databasePlayer) {
        return isSupporterPermissionList(databasePlayer.getPermissions());
    }

    @Deprecated
    public static boolean isPatreon(Player player) {
        return isSupporter(player);
    }

    @Deprecated
    public static boolean isPatreon(DatabasePlayer databasePlayer) {
        return isSupporter(databasePlayer);
    }

    public static boolean isDefault(Player player) {
        return player.hasPermission(DEFAULT.permission);
    }

    private static boolean isSupporterPermissionList(List<String> permissions) {
        return permissions.contains(SUPPORTER.permission)
                || permissions.contains(LEGACY_PATREON_PERMISSION)
                || permissions.contains(CONTENT_CREATOR.permission)
                || permissions.stream().anyMatch(permission -> permission.startsWith(TEBEX_SUPPORTER_PERMISSION_PREFIX));
    }

    private static void validateMountSupporterAccess(UUID uuid, boolean hasSupporter) {
        DatabasePlayer databasePlayer = DatabaseManager.getPlayer(uuid);
        if (!databasePlayer.getMounts().applySupporterDefaults(hasSupporter)) {
            return;
        }
        DatabaseManager.queueUpdatePlayerAsync(databasePlayer);
    }

    private static void validateHonorificSupporterAccess(UUID uuid, boolean hasSupporter) {
        DatabasePlayer databasePlayer = DatabaseManager.getPlayer(uuid);
        HonorificProfile profile = databasePlayer.getHonorifics();
        if (!profile.validatePatreonAccess(hasSupporter)) {
            return;
        }
        DatabaseManager.queueUpdatePlayerAsync(databasePlayer);
        HonorificManager.refreshDisplays(Bukkit.getPlayer(uuid));
    }

    public static void sendMessageToDebug(WarlordsEntity player, Component message) {
        if (player.getEntity().hasPermission("warlords.database.messagefeed")) {
            player.getEntity().sendMessage(DEBUG.getColoredName().append(CHAT_ARROW).append(message));
        }
    }

    public final String prefix;
    public final NamedTextColor prefixColor;
    public final String permission;

    Permissions(String prefix, NamedTextColor prefixColor, String permission) {
        this.prefix = prefix;
        this.prefixColor = prefixColor;
        this.permission = permission;
    }

    public boolean contains(Player player) {
        return this == SUPPORTER ? isSupporter(player) : player.hasPermission(permission);
    }
}
