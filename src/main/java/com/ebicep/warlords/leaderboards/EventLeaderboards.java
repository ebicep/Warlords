package com.ebicep.warlords.leaderboards;

import com.ebicep.holograms.Hologram;
import com.ebicep.holograms.HologramDataText;
import com.ebicep.holograms.HologramManager;
import com.ebicep.holograms.VisibilityType;
import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.database.DatabaseHealth;
import com.ebicep.warlords.database.DatabaseManager;
import com.ebicep.warlords.database.repositories.events.pojos.DatabaseGameEvent;
import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.permissions.Permissions;
import com.ebicep.warlords.util.bukkit.ComponentBuilder;
import com.ebicep.warlords.util.chat.ChatUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import javax.annotation.Nullable;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

/**
 * The current game event's lobby boards. The site worker doesn't rank events, so the server reads the event's players,
 * keeps only the lines to show, and lets go of the players. Runs while {@link GameLeaderboards} does. Main thread only.
 */
public final class EventLeaderboards {

    private static final Duration REFRESH_EVERY = Duration.ofMinutes(5);
    private static final String PREFIX = "glb_event_";

    private static final List<Hologram> HOLOGRAMS = new ArrayList<>();
    /**
     * What each board shows, by {@link EventBoard#subtitle()}.
     */
    private static Map<String, BoardText> texts = Map.of();
    /**
     * The event {@link #HOLOGRAMS} are for.
     */
    @Nullable
    private static DatabaseGameEvent shownEvent;
    private static boolean loading = false;
    @Nullable
    private static BukkitTask refresher;

    private EventLeaderboards() {
    }

    static void start() {
        long ticks = REFRESH_EVERY.toSeconds() * 20;
        refresher = Bukkit.getScheduler().runTaskTimer(Warlords.getInstance(), () -> {
            DatabaseGameEvent event = DatabaseGameEvent.currentGameEvent;
            // a while after the end, so games that were still being saved are counted
            if (event != null && Instant.now().isBefore(event.getEndDate().plus(REFRESH_EVERY.multipliedBy(2)))) {
                reload();
            }
        }, ticks, ticks);
        reload();
    }

    static void stop() {
        if (refresher != null) {
            refresher.cancel();
            refresher = null;
        }
        clear();
    }

    private static void clear() {
        HOLOGRAMS.forEach(Hologram::deleteHologram);
        HOLOGRAMS.clear();
        texts = Map.of();
        shownEvent = null;
    }

    /**
     * Ranks the current event's players again. Does nothing if there is no event or the boards aren't running.
     */
    public static void reload() {
        DatabaseGameEvent event = DatabaseGameEvent.currentGameEvent;
        if (!GameLeaderboards.isRunning() || event == null || loading || !DatabaseHealth.isOperational()) {
            return;
        }
        loading = true;
        long start = System.nanoTime();
        List<EventBoard> boards = event.getEvent().getLeaderboards(event.getStartDateSecond());
        Bukkit.getScheduler().runTaskAsynchronously(Warlords.getInstance(), () -> {
            Map<EventBoard, List<Row>> rows = null;
            try {
                rows = findRows(event, boards);
            } catch (Exception e) {
                ChatUtils.MessageType.LEADERBOARDS.sendErrorMessage(e);
            }
            Map<EventBoard, List<Row>> loaded = rows;
            Bukkit.getScheduler().runTask(Warlords.getInstance(), () -> {
                loading = false;
                if (loaded == null || !GameLeaderboards.isRunning()) {
                    return;
                }
                if (DatabaseGameEvent.currentGameEvent != event) {
                    reload();
                    return;
                }
                show(event, boards, loaded);
                ChatUtils.MessageType.LEADERBOARDS.sendMessage("Loaded " + boards.size() + " " + event.getEvent().name + " event leaderboards in " +
                        (System.nanoTime() - start) / 1_000_000 + "ms");
            });
        });
    }

    private static Map<EventBoard, List<Row>> findRows(DatabaseGameEvent event, List<EventBoard> boards) {
        Map<EventBoard, List<Row>> rows = new HashMap<>();
        boards.forEach(board -> rows.put(board, new ArrayList<>()));
        DatabaseManager.playerService.forEach(
                event.getEvent().getLeaderboardPlayersQuery(event.getStartDateSecond()),
                PlayersCollections.LIFETIME,
                databasePlayer -> boards.forEach(board -> {
                    Row row = row(board, databasePlayer);
                    if (row != null) {
                        rows.get(board).add(row);
                    }
                })
        );
        rows.values().forEach(boardRows -> boardRows.sort(Comparator.comparingDouble(Row::value).reversed()));
        return rows;
    }

    /**
     * @return null if the player isn't on the board
     */
    @Nullable
    static Row row(EventBoard board, DatabasePlayer databasePlayer) {
        if (databasePlayer.getUuid() == null || board.excluded() != null && board.excluded().test(databasePlayer)) {
            return null;
        }
        double value = board.value().apply(databasePlayer).doubleValue();
        // played another of the event's modes
        if (value == 0) {
            return null;
        }
        return new Row(
                databasePlayer.getUuid(),
                String.valueOf(databasePlayer.getName()),
                Permissions.getColor(databasePlayer),
                value,
                board.text().apply(databasePlayer)
        );
    }

    private static void show(DatabaseGameEvent event, List<EventBoard> boards, Map<EventBoard, List<Row>> rows) {
        Map<String, BoardText> loaded = new HashMap<>();
        // guilds are changed on the main thread, so read the tags here
        Map<UUID, Component> guildTags = GameLeaderboards.guildTags();
        boards.forEach(board -> loaded.put(board.subtitle(), boardText(board, rows.get(board), guildTags)));
        if (shownEvent != event) {
            clear();
            boards.forEach(EventLeaderboards::addHolograms);
            shownEvent = event;
        }
        texts = loaded;
        Bukkit.getOnlinePlayers().forEach(EventLeaderboards::refresh);
        // a game's end resets it before guilds have been given the game's points
        GuildLeaderboards.resetEventBoards();
    }

    private static void addHolograms(EventBoard board) {
        String name = board.subtitle();
        HOLOGRAMS.add(new Hologram.Builder(PREFIX + "board_" + name, board.location(), player -> {
            BoardText text = texts.get(name);
            return text == null ? null : text.pages().get(Math.min(text.pages().size() - 1, GameLeaderboards.selection(player).getPage()));
        }).setVisibility(VisibilityType.ALL).build());
        HOLOGRAMS.add(new Hologram.Builder(PREFIX + "position_" + name, board.location().clone().add(0, -0.5, 0), player -> {
            BoardText text = texts.get(name);
            return text == null ? null : text.position(player.getUniqueId());
        }).setVisibility(VisibilityType.ALL).build());
        HOLOGRAMS.subList(HOLOGRAMS.size() - 2, HOLOGRAMS.size()).forEach(HologramManager::addHologram);
    }

    static void refresh(Player player) {
        HOLOGRAMS.forEach(hologram -> HologramManager.refreshVisibility(player, hologram));
    }

    private static BoardText boardText(EventBoard board, List<Row> rows, Map<UUID, Component> guildTags) {
        List<HologramDataText> pages = new ArrayList<>();
        for (int page = 0; page < GameLeaderboardSnapshot.PAGES; page++) {
            ComponentBuilder text = ComponentBuilder.create(board.title(), NamedTextColor.AQUA, TextDecoration.BOLD)
                                                    .newLine(board.subtitle(), NamedTextColor.GRAY);
            if (rows.isEmpty() && page == 0) {
                text.newLine("No players yet", NamedTextColor.GRAY);
            }
            int from = page * GameLeaderboardSnapshot.PLAYERS_PER_PAGE;
            for (int i = from; i < from + GameLeaderboardSnapshot.PLAYERS_PER_PAGE && i < rows.size(); i++) {
                text.newLine((i + 1) + ". ", NamedTextColor.YELLOW).append(rows.get(i).line(guildTags));
            }
            pages.add(GameLeaderboardSnapshot.textData(text.build()));
        }
        Map<UUID, Integer> indexes = new HashMap<>();
        for (int i = 0; i < rows.size(); i++) {
            indexes.put(rows.get(i).uuid(), i);
        }
        return new BoardText(pages, rows, indexes, guildTags, new HashMap<>());
    }

    record Row(UUID uuid, String name, NamedTextColor color, double value, String text) {

        private Component line(Map<UUID, Component> guildTags) {
            return GameLeaderboardSnapshot.playerLine(name, color, guildTags.get(uuid), text);
        }
    }

    /**
     * @param indexes   each ranked player's index in the rows
     * @param positions ranked players' own lines, built as they look at the board
     */
    private record BoardText(
            List<HologramDataText> pages,
            List<Row> rows,
            Map<UUID, Integer> indexes,
            Map<UUID, Component> guildTags,
            Map<UUID, HologramDataText> positions
    ) {

        HologramDataText position(UUID uuid) {
            Integer index = indexes.get(uuid);
            if (index == null) {
                return GameLeaderboardSnapshot.NOT_RANKED;
            }
            return positions.computeIfAbsent(uuid, k -> GameLeaderboardSnapshot.textData(
                    ComponentBuilder.create((index + 1) + ". ", NamedTextColor.YELLOW, TextDecoration.BOLD)
                                    .append(rows.get(index).line(guildTags))
                                    .build()
            ));
        }
    }

}
