package com.ebicep.warlords.leaderboards;

import com.ebicep.holograms.*;
import com.ebicep.warlords.leaderboards.GameLeaderboardModel.Board;
import com.ebicep.warlords.leaderboards.GameLeaderboardModel.Category;
import com.ebicep.warlords.leaderboards.GameLeaderboardModel.GameType;
import com.ebicep.warlords.leaderboards.GameLeaderboardModel.Window;
import com.ebicep.warlords.util.bukkit.ComponentBuilder;
import com.ebicep.warlords.util.chat.ChatUtils;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.IntStream;

/**
 * The lobby holograms: one board and one "your rank" line per slot, and the switchers. Each hologram is shared by every
 * player and shows text for that player's selection, so switching changes no holograms, only what is sent.
 */
final class GameLeaderboardHolograms {

    private static final String PREFIX = "glb_";
    private static final InteractData SWITCHER_INTERACT = new InteractData(2f, -1, true);

    private GameLeaderboardHolograms() {
    }

    /**
     * Creates and registers every hologram. Returns none if the lobby world isn't loaded.
     */
    static List<Hologram> create() {
        List<Hologram> holograms = new ArrayList<>();
        for (GameLeaderboardSlot slot : GameLeaderboardSlot.VALUES) {
            Location location = slot.location();
            if (location == null) {
                ChatUtils.MessageType.LEADERBOARDS.sendErrorMessage("Not adding game leaderboard holograms - world " + GameLeaderboardSlot.WORLD + " isn't loaded");
                return List.of();
            }
            holograms.add(new Hologram.Builder(PREFIX + "board_" + slot.name(), location, player -> {
                GameLeaderboardSnapshot snapshot = GameLeaderboards.snapshot();
                GameLeaderboardSelection.Resolved view = GameLeaderboards.resolvedSelection(player);
                if (snapshot == null || view == null) {
                    return null;
                }
                return snapshot.page(view, slot, GameLeaderboards.selection(player).getPage());
            }).setVisibility(VisibilityType.ALL).build());
            holograms.add(new Hologram.Builder(PREFIX + "position_" + slot.name(), location.clone().add(0, -0.5, 0), player -> {
                GameLeaderboardSnapshot snapshot = GameLeaderboards.snapshot();
                GameLeaderboardSelection.Resolved view = GameLeaderboards.resolvedSelection(player);
                if (snapshot == null || view == null) {
                    return null;
                }
                Board board = snapshot.board(view, slot);
                return board == null ? null : GameLeaderboards.positionText(player, view, board);
            }).setVisibility(VisibilityType.ALL).build());
        }

        holograms.addAll(switcher(GameLeaderboardSlot.Switcher.PAGE, "Page", new Options<>(
                player -> IntStream.range(0, GameLeaderboardSnapshot.PAGES).boxed().toList(),
                player -> GameLeaderboards.selection(player).getPage(),
                page -> (page * GameLeaderboardSnapshot.PLAYERS_PER_PAGE + 1) + " - " + (page + 1) * GameLeaderboardSnapshot.PLAYERS_PER_PAGE,
                (player, page) -> GameLeaderboards.selection(player).setPage(page)
        )));
        holograms.addAll(switcher(GameLeaderboardSlot.Switcher.GAME_TYPE, "GameType", new Options<GameType>(
                player -> {
                    GameLeaderboardSnapshot snapshot = GameLeaderboards.snapshot();
                    return snapshot == null ? List.of() : snapshot.meta().gameTypes();
                },
                player -> {
                    GameLeaderboardSelection.Resolved view = GameLeaderboards.resolvedSelection(player);
                    return view == null ? null : view.gameType();
                },
                GameType::label,
                (player, gameType) -> GameLeaderboards.selection(player).setGameType(gameType)
        )));
        holograms.addAll(switcher(GameLeaderboardSlot.Switcher.CATEGORY, "Category", new Options<Category>(
                player -> {
                    GameLeaderboardSelection.Resolved view = GameLeaderboards.resolvedSelection(player);
                    return view == null ? List.of() : view.gameType().categories();
                },
                player -> {
                    GameLeaderboardSelection.Resolved view = GameLeaderboards.resolvedSelection(player);
                    return view == null ? null : view.category();
                },
                Category::label,
                (player, category) -> GameLeaderboards.selection(player).setCategory(category)
        )));
        holograms.addAll(switcher(GameLeaderboardSlot.Switcher.TIME, "Time", new Options<Window>(
                player -> {
                    GameLeaderboardSnapshot snapshot = GameLeaderboards.snapshot();
                    return snapshot == null ? List.of() : snapshot.meta().windows();
                },
                player -> {
                    GameLeaderboardSelection.Resolved view = GameLeaderboards.resolvedSelection(player);
                    return view == null ? null : view.window();
                },
                Window::label,
                (player, window) -> GameLeaderboards.selection(player).setWindow(window)
        )));

        holograms.forEach(HologramManager::addHologram);
        return holograms;
    }

    /**
     * A switcher's choices for one player.
     *
     * @param options  every choice, in order
     * @param selected the current choice, or null if there are none
     * @param label    a choice's text
     * @param select   applies a choice
     */
    private record Options<T>(
            Function<Player, List<T>> options,
            Function<Player, T> selected,
            Function<T, String> label,
            BiConsumer<Player, T> select
    ) {

        /**
         * The choice {@code offset} away from the selected one, wrapping, or null if there is no such distinct choice.
         */
        @Nullable
        T relative(Player player, int offset) {
            List<T> values = options.apply(player);
            T current = selected.apply(player);
            int index = values.indexOf(current);
            if (index == -1) {
                return null;
            }
            if (offset == 0) {
                return current;
            }
            // with two choices only show the other one once, after the selected one
            if (values.size() == 1 || values.size() == 2 && offset < 0) {
                return null;
            }
            return values.get(Math.floorMod(index + offset, values.size()));
        }
    }

    /**
     * Three stacked lines, as the old switchers had: the choice before the selected one at the bottom, the selected one
     * in the middle, the one after it on top. Clicking the top or bottom line moves to it.
     */
    private static <T> List<Hologram> switcher(GameLeaderboardSlot.Switcher switcher, String name, Options<T> options) {
        Location location = switcher.location();
        if (location == null) {
            return List.of();
        }
        location = location.clone().add(0, -1.25, 0);
        List<Hologram> holograms = new ArrayList<>();
        int[] offsets = {-1, 0, 1};
        for (int i = 0; i < offsets.length; i++) {
            int offset = offsets[i];
            Hologram.Builder builder = new Hologram.Builder(PREFIX + "switch_" + name + i, location.clone(), player -> {
                T value = options.relative(player, offset);
                if (value == null) {
                    return null;
                }
                return GameLeaderboardSnapshot.textData(ComponentBuilder.create(options.label().apply(value), NamedTextColor.AQUA).build());
            }).setVisibility(VisibilityType.ALL);
            if (offset != 0) {
                builder.setInteract(player -> {
                    T value = options.relative(player, offset);
                    if (value != null) {
                        options.select().accept(player, value);
                        GameLeaderboards.refresh(player);
                    }
                    return false;
                }, player -> SWITCHER_INTERACT);
            }
            holograms.add(builder.build());
            location.add(0, 0.4, 0);
        }
        return holograms;
    }
}
