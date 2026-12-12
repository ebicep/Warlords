package com.ebicep.warlords.leaderboards;

import com.ebicep.holograms.Hologram;
import com.ebicep.holograms.HologramDataText;
import com.ebicep.holograms.HologramManager;
import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.database.DatabaseHealth;
import com.ebicep.warlords.database.DatabaseManager;
import com.ebicep.warlords.database.leaderboards.guilds.GuildLeaderboardManager;
import com.ebicep.warlords.featureflags.FeatureFlags;
import com.ebicep.warlords.guilds.Guild;
import com.ebicep.warlords.guilds.GuildManager;
import com.ebicep.warlords.guilds.GuildPlayer;
import com.ebicep.warlords.guilds.GuildTag;
import com.ebicep.warlords.leaderboards.GameLeaderboardModel.*;
import com.ebicep.warlords.permissions.Permissions;
import com.ebicep.warlords.player.general.CustomScoreboard;
import com.ebicep.warlords.util.bukkit.ComponentBuilder;
import com.ebicep.warlords.util.chat.ChatUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import javax.annotation.Nullable;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Lobby leaderboards that show what the site worker ranks from the stat rollups. The server keeps only each board's top
 * players and the online players' own ranks, and reloads them when the worker finishes a sync (every 10 minutes).
 * <p>
 * Replaces {@code com.ebicep.warlords.database.leaderboards.stats}. Off unless the {@value #FEATURE_FLAG} feature flag
 * is on at startup or {@code /gameleaderboards enable} is run; the old boards are turned off while this runs.
 */
public final class GameLeaderboards implements Listener {

    public static final String FEATURE_FLAG = "gameLeaderboards";
    /**
     * How often to check whether the worker has finished a newer sync, in ticks.
     */
    private static final long POLL_TICKS = 20 * 60;

    private static final Map<UUID, GameLeaderboardSelection> SELECTIONS = new HashMap<>();
    /**
     * Online players' ranks, keyed {@link #resultKey}. Missing while a player's ranks are loading.
     */
    private static final Map<UUID, PlayerRanks> RANKS = new HashMap<>();
    private static final AtomicBoolean LOADING = new AtomicBoolean(false);
    private static final GameLeaderboards LISTENER = new GameLeaderboards();
    private static final List<Hologram> HOLOGRAMS = new ArrayList<>();
    /**
     * The layout {@link #HOLOGRAMS} were built from, or null before the first load.
     */
    @Nullable
    private static Layout layout;

    private static boolean running = false;
    @Nullable
    private static volatile GameLeaderboardSnapshot snapshot;
    @Nullable
    private static BukkitTask poller;

    private GameLeaderboards() {
    }

    public static boolean enabledAtStartup() {
        return FeatureFlags.isFeatureEnabled(FEATURE_FLAG, false, null);
    }

    public static boolean isRunning() {
        return running;
    }

    /**
     * The key board results and ranks are stored under: a window and a {@link Board#key board key}.
     */
    public static String resultKey(String windowKey, String boardKey) {
        return windowKey + "|" + boardKey;
    }

    /**
     * Loads the boards; the first load creates the holograms from the published layout. Call on the main thread.
     */
    public static void start() {
        if (running) {
            return;
        }
        if (!Warlords.hologramsEnabled || !DatabaseManager.enabled) {
            ChatUtils.MessageType.LEADERBOARDS.sendErrorMessage("Not starting game leaderboards - holograms or the database are disabled");
            return;
        }
        running = true;
        Bukkit.getPluginManager().registerEvents(LISTENER, Warlords.getInstance());
        poller = Bukkit.getScheduler().runTaskTimerAsynchronously(Warlords.getInstance(), GameLeaderboards::poll, POLL_TICKS, POLL_TICKS);
        reload();
        EventLeaderboards.start();
        ChatUtils.MessageType.LEADERBOARDS.sendMessage("Started game leaderboards");
    }

    /**
     * Removes the holograms and forgets the boards. Call on the main thread.
     */
    public static void stop() {
        if (!running) {
            return;
        }
        running = false;
        HandlerList.unregisterAll(LISTENER);
        if (poller != null) {
            poller.cancel();
            poller = null;
        }
        clearHolograms();
        EventLeaderboards.stop();
        SELECTIONS.clear();
        RANKS.clear();
        snapshot = null;
        ChatUtils.MessageType.LEADERBOARDS.sendMessage("Stopped game leaderboards");
    }

    private static void poll() {
        if (!running || LOADING.get() || !DatabaseHealth.isOperational()) {
            return;
        }
        try {
            Instant updatedAt = GameLeaderboardRepository.findUpdatedAt();
            GameLeaderboardSnapshot current = snapshot;
            if (updatedAt != null && (current == null || !updatedAt.equals(current.updatedAt()))) {
                Bukkit.getScheduler().runTask(Warlords.getInstance(), GameLeaderboards::reload);
            }
        } catch (Exception e) {
            ChatUtils.MessageType.LEADERBOARDS.sendErrorMessage(e);
        }
    }

    /**
     * Loads the latest sync, then swaps it in and refreshes every player's boards. Call on the main thread; does nothing
     * if a load is already running.
     */
    public static void reload() {
        if (!running || !LOADING.compareAndSet(false, true)) {
            return;
        }
        // guilds are changed on the main thread, so read the tags here
        Map<UUID, Component> guildTags = guildTags();
        List<UUID> online = Bukkit.getOnlinePlayers().stream().map(Player::getUniqueId).toList();
        long start = System.nanoTime();
        Bukkit.getScheduler().runTaskAsynchronously(Warlords.getInstance(), () -> {
            try {
                Meta meta = GameLeaderboardRepository.findMeta();
                if (meta == null) {
                    ChatUtils.MessageType.LEADERBOARDS.sendErrorMessage("No game leaderboards yet - the site worker hasn't synced them");
                    LOADING.set(false);
                    return;
                }
                Map<String, BoardResult> results = GameLeaderboardRepository.findBoards();
                Set<UUID> listed = new HashSet<>();
                results.values().forEach(result -> result.entries().forEach(entry -> {
                    UUID uuid = GameLeaderboardRepository.parseUuid(entry.uuid());
                    if (uuid != null) {
                        listed.add(uuid);
                    }
                }));
                Map<UUID, NamedTextColor> nameColors = GameLeaderboardRepository.findNameColors(listed);
                GameLeaderboardSnapshot loaded = GameLeaderboardSnapshot.build(meta, results, nameColors, guildTags);
                Map<UUID, Map<String, Rank>> ranks = GameLeaderboardRepository.findRanks(online);
                Bukkit.getScheduler().runTask(Warlords.getInstance(), () -> {
                    LOADING.set(false);
                    if (!running) {
                        return;
                    }
                    if (!loaded.meta().layout().equals(layout)) {
                        // a spot or switcher was added, removed or moved
                        clearHolograms();
                        layout = loaded.meta().layout();
                        HOLOGRAMS.addAll(GameLeaderboardHolograms.create(layout));
                        ChatUtils.MessageType.LEADERBOARDS.sendMessage("Built " + HOLOGRAMS.size() + " game leaderboard holograms from " +
                                layout.spots().size() + " spots and " + layout.switchers().size() + " switchers");
                    }
                    loaded.unknownSpotBoards().forEach(board ->
                            ChatUtils.MessageType.LEADERBOARDS.sendErrorMessage("Game leaderboard " + board + " names a spot the layout doesn't define, so it isn't shown"));
                    snapshot = loaded;
                    // players who joined during the load keep the ranks their join loaded
                    ranks.forEach((uuid, playerRanks) -> RANKS.put(uuid, new PlayerRanks(playerRanks)));
                    Bukkit.getOnlinePlayers().forEach(player -> {
                        refresh(player);
                        if (!isPveSelected(player)) {
                            // shows the ranked stats
                            CustomScoreboard.getPlayerScoreboard(player).giveMainLobbyScoreboard();
                        }
                    });
                    ChatUtils.MessageType.LEADERBOARDS.sendMessage("Loaded " + loaded.boardCount() + " game leaderboards from the sync at " +
                            loaded.updatedAt() + " in " + (System.nanoTime() - start) / 1_000_000 + "ms");
                });
            } catch (Exception e) {
                LOADING.set(false);
                ChatUtils.MessageType.LEADERBOARDS.sendErrorMessage(e);
            }
        });
    }

    private static void clearHolograms() {
        HOLOGRAMS.forEach(Hologram::deleteHologram);
        HOLOGRAMS.clear();
        layout = null;
    }

    private static Map<UUID, Component> guildTags() {
        Map<UUID, Component> tags = new HashMap<>();
        for (Guild guild : GuildManager.GUILDS) {
            GuildTag tag = guild.getTag();
            if (guild.getDisbandDate() != null || tag == null) {
                continue;
            }
            Component component = tag.getTag(false);
            for (GuildPlayer guildPlayer : guild.getPlayers()) {
                tags.put(guildPlayer.getUUID(), component);
            }
        }
        return tags;
    }

    /**
     * Shows a player the boards, switchers and ranks for their selection.
     */
    public static void refresh(Player player) {
        if (!running) {
            return;
        }
        HOLOGRAMS.forEach(hologram -> HologramManager.refreshVisibility(player, hologram));
    }

    /**
     * Shows a player everything that follows their selection, after it changed.
     */
    static void showSelection(Player player) {
        refresh(player);
        EventLeaderboards.refresh(player);
        GuildLeaderboardManager.resetVisibility(player);
        CustomScoreboard.getPlayerScoreboard(player).giveMainLobbyScoreboard();
    }

    @Nullable
    public static GameLeaderboardSnapshot snapshot() {
        return snapshot;
    }

    public static GameLeaderboardSelection selection(Player player) {
        return SELECTIONS.computeIfAbsent(player.getUniqueId(), uuid -> new GameLeaderboardSelection());
    }

    @Nullable
    public static GameLeaderboardSelection.Resolved resolvedSelection(Player player) {
        GameLeaderboardSnapshot current = snapshot;
        return current == null ? null : selection(player).resolve(current.meta());
    }

    /**
     * Whether the player has a PvE game type selected, as they do until they pick another.
     */
    public static boolean isPveSelected(Player player) {
        GameLeaderboardSelection.Resolved view = resolvedSelection(player);
        return view == null || view.gameType().isPve();
    }

    /**
     * The player's value on a board of a view, or null if they aren't ranked on it or their ranks are loading.
     */
    @Nullable
    public static Double value(Player player, GameLeaderboardSelection.Resolved view, String boardId) {
        PlayerRanks playerRanks = RANKS.get(player.getUniqueId());
        for (Board board : view.category().boards()) {
            if (playerRanks != null && board.id().equals(boardId)) {
                Rank rank = playerRanks.ranks.get(resultKey(view.window().key(), board.key(view.gameType(), view.category())));
                return rank == null ? null : rank.value();
            }
        }
        return null;
    }

    /**
     * The player's own place on the board in a slot, or null if there is no board there or their ranks are loading.
     */
    @Nullable
    public static HologramDataText positionText(Player player, GameLeaderboardSelection.Resolved view, Board board) {
        PlayerRanks playerRanks = RANKS.get(player.getUniqueId());
        if (playerRanks == null) {
            return null;
        }
        String key = resultKey(view.window().key(), board.key(view.gameType(), view.category()));
        return playerRanks.text.computeIfAbsent(key, k -> {
            Rank rank = playerRanks.ranks.get(k);
            if (rank == null) {
                return GameLeaderboardSnapshot.NOT_RANKED;
            }
            Component guildTag = guildTag(player.getUniqueId());
            return GameLeaderboardSnapshot.textData(ComponentBuilder
                    .create(rank.rank() + ". ", NamedTextColor.YELLOW, TextDecoration.BOLD)
                    .append(GameLeaderboardSnapshot.playerLine(
                            player.getName(),
                            player.getUniqueId(),
                            rank.value(),
                            board.format(),
                            Map.of(player.getUniqueId(), Permissions.getColor(player)),
                            guildTag == null ? Map.of() : Map.of(player.getUniqueId(), guildTag)
                    ))
                    .build());
        });
    }

    @Nullable
    static Component guildTag(UUID uuid) {
        var guildPlayer = GuildManager.getGuildAndGuildPlayerFromPlayer(uuid);
        if (guildPlayer == null || guildPlayer.getA().getTag() == null) {
            return null;
        }
        return guildPlayer.getA().getTag().getTag(false);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        Bukkit.getScheduler().runTaskAsynchronously(Warlords.getInstance(), () -> {
            try {
                Map<String, Rank> ranks = GameLeaderboardRepository.findRanks(List.of(uuid)).getOrDefault(uuid, Map.of());
                Bukkit.getScheduler().runTask(Warlords.getInstance(), () -> {
                    Player player = Bukkit.getPlayer(uuid);
                    if (!running || player == null) {
                        return;
                    }
                    RANKS.put(uuid, new PlayerRanks(ranks));
                    refresh(player);
                });
            } catch (Exception e) {
                ChatUtils.MessageType.LEADERBOARDS.sendErrorMessage(e);
            }
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        SELECTIONS.remove(uuid);
        RANKS.remove(uuid);
    }

    /**
     * A player's ranks, and the position text built from them as the player looks at boards.
     */
    private record PlayerRanks(Map<String, Rank> ranks, Map<String, HologramDataText> text) {

        PlayerRanks(Map<String, Rank> ranks) {
            this(ranks, new HashMap<>());
        }
    }
}
