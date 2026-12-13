package com.ebicep.warlords.leaderboards;

import com.ebicep.holograms.HologramDataText;
import com.ebicep.warlords.leaderboards.GameLeaderboardModel.*;
import com.ebicep.warlords.util.bukkit.ComponentBuilder;
import com.ebicep.warlords.util.java.NumberFormat;
import com.ebicep.warlords.util.java.StringUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Display;

import javax.annotation.Nullable;
import java.time.Instant;
import java.util.*;

/**
 * One worker sync's boards, with every page's text built up front: hologram data functions run many times a second,
 * so they only look text up. Never changed once built; a new sync builds a new one.
 */
public final class GameLeaderboardSnapshot {

    public static final int PLAYERS_PER_PAGE = 10;
    /**
     * The worker keeps the top 50 of each board.
     */
    public static final int PAGES = 5;
    static final HologramDataText NOT_RANKED = textData(Component.text("You aren't on this board yet", NamedTextColor.GRAY));

    private final Meta meta;
    private final Map<String, BoardResult> results;
    /**
     * {@link #viewKey} -> spot name -> the board shown there.
     */
    private final Map<String, Map<String, Board>> boardsBySpot = new HashMap<>();
    /**
     * {@link #viewKey} -> spot name -> one text per page.
     */
    private final Map<String, Map<String, HologramDataText[]>> pages = new HashMap<>();
    /**
     * Boards naming a spot the layout doesn't have; they are never shown.
     */
    private final List<String> unknownSpotBoards = new ArrayList<>();

    private GameLeaderboardSnapshot(Meta meta, Map<String, BoardResult> results) {
        this.meta = meta;
        this.results = results;
    }

    /**
     * @param nameColors name colors of players on the boards; anyone missing is shown in the default color
     * @param guildTags  guild tags of players on the boards; anyone missing is shown without one
     */
    public static GameLeaderboardSnapshot build(
            Meta meta,
            Map<String, BoardResult> results,
            Map<UUID, NamedTextColor> nameColors,
            Map<UUID, Component> guildTags
    ) {
        GameLeaderboardSnapshot snapshot = new GameLeaderboardSnapshot(meta, results);
        Set<String> spotNames = new HashSet<>();
        meta.layout().spots().forEach(spot -> spotNames.add(spot.name()));
        for (GameType gameType : meta.gameTypes()) {
            for (Category category : gameType.categories()) {
                Map<String, Board> slotBoards = new HashMap<>();
                for (Board board : category.boards()) {
                    if (spotNames.contains(board.slot())) {
                        slotBoards.put(board.slot(), board);
                    } else {
                        snapshot.unknownSpotBoards.add(board.key(gameType, category) + " -> " + board.slot());
                    }
                }
                for (Window window : meta.windows()) {
                    String viewKey = viewKey(gameType, category, window);
                    snapshot.boardsBySpot.put(viewKey, slotBoards);
                    Map<String, HologramDataText[]> slotPages = new HashMap<>();
                    slotBoards.forEach((slot, board) -> {
                        BoardResult result = results.get(GameLeaderboards.resultKey(window.key(), board.key(gameType, category)));
                        slotPages.put(slot, buildPages(gameType, category, window, board, result, nameColors, guildTags));
                    });
                    snapshot.pages.put(viewKey, slotPages);
                }
            }
        }
        return snapshot;
    }

    private static HologramDataText[] buildPages(
            GameType gameType,
            Category category,
            Window window,
            Board board,
            @Nullable BoardResult result,
            Map<UUID, NamedTextColor> nameColors,
            Map<UUID, Component> guildTags
    ) {
        List<Entry> entries = result == null ? List.of() : result.entries();
        String subtitle = gameType.subtitle()
                + (gameType.categories().size() > 1 ? " - " + category.label() : "")
                + " - " + window.label();
        List<Component> rows = entries.stream()
                                      .map(entry -> playerLine(
                                              entry.name(),
                                              GameLeaderboardRepository.parseUuid(entry.uuid()),
                                              entry.value(),
                                              board.format(),
                                              nameColors,
                                              guildTags
                                      ))
                                      .toList();
        return pages(window.label() + " " + board.title(), subtitle, rows);
    }

    /**
     * @param rows each place's line without its number, best first. Anything past the last page is left out
     * @return {@link #PAGES} pages, numbered rows under the title and subtitle
     */
    static HologramDataText[] pages(String title, String subtitle, List<Component> rows) {
        HologramDataText[] pages = new HologramDataText[PAGES];
        for (int page = 0; page < PAGES; page++) {
            ComponentBuilder text = ComponentBuilder.create(title, NamedTextColor.AQUA, TextDecoration.BOLD)
                                                    .newLine(subtitle, NamedTextColor.GRAY);
            if (rows.isEmpty() && page == 0) {
                text.newLine("No players yet", NamedTextColor.GRAY);
            }
            int from = page * PLAYERS_PER_PAGE;
            for (int i = from; i < from + PLAYERS_PER_PAGE && i < rows.size(); i++) {
                text.newLine((i + 1) + ". ", NamedTextColor.YELLOW).append(rows.get(i));
            }
            pages[page] = textData(text.build());
        }
        return pages;
    }

    /**
     * {@code name [tag] - value}.
     */
    static Component playerLine(
            String name,
            @Nullable UUID uuid,
            double value,
            Format format,
            Map<UUID, NamedTextColor> nameColors,
            Map<UUID, Component> guildTags
    ) {
        NamedTextColor color = uuid == null ? null : nameColors.get(uuid);
        Component guildTag = uuid == null ? null : guildTags.get(uuid);
        return playerLine(name, color, guildTag, formatValue(value, format));
    }

    static Component playerLine(String name, @Nullable NamedTextColor color, @Nullable Component guildTag, String value) {
        return ComponentBuilder.create(name, color == null ? NamedTextColor.AQUA : color)
                               .space()
                               .append(guildTag == null ? Component.empty() : guildTag)
                               .text(" - ", NamedTextColor.GRAY)
                               .text(value)
                               .build();
    }

    public static String formatValue(double value, Format format) {
        return switch (format) {
            case NUMBER -> NumberFormat.addCommaAndRound(value);
            case PERCENT -> NumberFormat.addCommaAndRoundHundredths(value * 100) + "%";
            case DURATION -> StringUtils.formatTimeLeft(Math.round(value / 20));
        };
    }

    static HologramDataText textData(Component component) {
        return new HologramDataText.Builder<>(component)
                .setBillboard(Display.Billboard.VERTICAL)
                .build();
    }

    static String viewKey(GameType gameType, Category category, Window window) {
        return gameType.id() + "|" + category.id() + "|" + window.key();
    }

    public Meta meta() {
        return meta;
    }

    public Instant updatedAt() {
        return meta.updatedAt();
    }

    public List<String> unknownSpotBoards() {
        return unknownSpotBoards;
    }

    public int boardCount() {
        return results.size();
    }

    @Nullable
    public BoardResult result(String resultKey) {
        return results.get(resultKey);
    }

    @Nullable
    public HologramDataText page(GameLeaderboardSelection.Resolved view, String spot, int page) {
        Map<String, HologramDataText[]> slotPages = pages.get(viewKey(view.gameType(), view.category(), view.window()));
        if (slotPages == null) {
            return null;
        }
        HologramDataText[] boardPages = slotPages.get(spot);
        if (boardPages == null) {
            return null;
        }
        return boardPages[Math.max(0, Math.min(boardPages.length - 1, page))];
    }

    /**
     * The board shown in a spot, or null if the selected category has none there.
     */
    @Nullable
    public Board board(GameLeaderboardSelection.Resolved view, String spot) {
        Map<String, Board> slotBoards = boardsBySpot.get(viewKey(view.gameType(), view.category(), view.window()));
        return slotBoards == null ? null : slotBoards.get(spot);
    }
}
