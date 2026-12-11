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

    private final Meta meta;
    private final Map<String, BoardResult> results;
    /**
     * {@link #viewKey} -> slot -> the board shown there.
     */
    private final Map<String, Map<GameLeaderboardSlot, Board>> boardsBySlot = new HashMap<>();
    /**
     * {@link #viewKey} -> slot -> one text per page.
     */
    private final Map<String, Map<GameLeaderboardSlot, HologramDataText[]>> pages = new HashMap<>();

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
        for (GameType gameType : meta.gameTypes()) {
            for (Category category : gameType.categories()) {
                Map<GameLeaderboardSlot, Board> slotBoards = new EnumMap<>(GameLeaderboardSlot.class);
                for (Board board : category.boards()) {
                    GameLeaderboardSlot slot = GameLeaderboardSlot.fromName(board.slot());
                    if (slot != null) {
                        slotBoards.put(slot, board);
                    }
                }
                for (Window window : meta.windows()) {
                    String viewKey = viewKey(gameType, category, window);
                    snapshot.boardsBySlot.put(viewKey, slotBoards);
                    Map<GameLeaderboardSlot, HologramDataText[]> slotPages = new EnumMap<>(GameLeaderboardSlot.class);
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
        HologramDataText[] pages = new HologramDataText[PAGES];
        for (int page = 0; page < PAGES; page++) {
            ComponentBuilder text = ComponentBuilder.create(window.label() + " " + board.title(), NamedTextColor.AQUA, TextDecoration.BOLD)
                                                    .newLine(subtitle, NamedTextColor.GRAY);
            int from = page * PLAYERS_PER_PAGE;
            if (entries.isEmpty() && page == 0) {
                text.newLine("No players yet", NamedTextColor.GRAY);
            }
            for (int i = from; i < from + PLAYERS_PER_PAGE && i < entries.size(); i++) {
                Entry entry = entries.get(i);
                UUID uuid = GameLeaderboardRepository.parseUuid(entry.uuid());
                text.newLine((i + 1) + ". ", NamedTextColor.YELLOW)
                    .append(playerLine(entry.name(), uuid, entry.value(), board.format(), nameColors, guildTags));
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
        return ComponentBuilder.create(name, color == null ? NamedTextColor.AQUA : color)
                               .space()
                               .append(guildTag == null ? Component.empty() : guildTag)
                               .text(" - ", NamedTextColor.GRAY)
                               .text(formatValue(value, format))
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

    public int boardCount() {
        return results.size();
    }

    @Nullable
    public BoardResult result(String resultKey) {
        return results.get(resultKey);
    }

    @Nullable
    public HologramDataText page(GameLeaderboardSelection.Resolved view, GameLeaderboardSlot slot, int page) {
        Map<GameLeaderboardSlot, HologramDataText[]> slotPages = pages.get(viewKey(view.gameType(), view.category(), view.window()));
        if (slotPages == null) {
            return null;
        }
        HologramDataText[] boardPages = slotPages.get(slot);
        if (boardPages == null) {
            return null;
        }
        return boardPages[Math.max(0, Math.min(boardPages.length - 1, page))];
    }

    /**
     * The board shown in a slot, or null if the selected category has none there.
     */
    @Nullable
    public Board board(GameLeaderboardSelection.Resolved view, GameLeaderboardSlot slot) {
        Map<GameLeaderboardSlot, Board> slotBoards = boardsBySlot.get(viewKey(view.gameType(), view.category(), view.window()));
        return slotBoards == null ? null : slotBoards.get(slot);
    }
}
