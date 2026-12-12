package com.ebicep.warlords.database.leaderboards.events;

import com.ebicep.holograms.Hologram;
import com.ebicep.holograms.HologramManager;
import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.database.leaderboards.stats.StatsLeaderboardManager;
import com.ebicep.warlords.database.repositories.events.pojos.DatabaseGameEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.HashMap;

/**
 * @deprecated Replaced by the {@code com.ebicep.warlords.leaderboards} package, which shows boards the site worker ranks. Kept until that system replaces this one; don't build on it.
 */
@Deprecated
public class EventsLeaderboardManager {

    public static final HashMap<EventLeaderboard, String> EVENT_LEADERBOARDS = new HashMap<>();

    public static void create() {
        if (!Warlords.hologramsEnabled || !StatsLeaderboardManager.enabled) {
            return;
        }
        DatabaseGameEvent currentGameEvent = DatabaseGameEvent.currentGameEvent;
        if (currentGameEvent == null) {
            return;
        }
        long eventStart = currentGameEvent.getStartDateSecond();
        currentGameEvent.getEvent().getLeaderboards(eventStart).forEach(board -> EVENT_LEADERBOARDS.put(
                new EventLeaderboard(
                        eventStart,
                        board.title(),
                        board.location(),
                        (databasePlayer, time) -> board.value().apply(databasePlayer),
                        (databasePlayer, time) -> board.text().apply(databasePlayer),
                        board.excluded()
                ),
                board.subtitle()
        ));
        EVENT_LEADERBOARDS.forEach((eventLeaderboard, s) -> eventLeaderboard.resetHolograms(null, "", s));
        Bukkit.getOnlinePlayers().forEach(EventsLeaderboardManager::resetVisibility);
    }

    public static void clearHolograms() {
        EVENT_LEADERBOARDS.forEach((eventLeaderboard, s) -> {
            eventLeaderboard.getSortedHolograms()
                            .stream()
                            .flatMap(Collection::stream)
                            .forEach(Hologram::deleteHologram);
            eventLeaderboard.getSortedHolograms().clear();
        });
    }

    public static void resetVisibility(Player player) {
        if (!Warlords.hologramsEnabled || !StatsLeaderboardManager.enabled) {
            return;
        }
        StatsLeaderboardManager.validatePlayerHolograms(player);
        EVENT_LEADERBOARDS.forEach((eventLeaderboard, s) -> {
            eventLeaderboard.getSortedHolograms()
                            .stream()
                            .flatMap(Collection::stream)
                            .forEach(hologram -> HologramManager.updateHologram(player, hologram));
        });
    }

}
