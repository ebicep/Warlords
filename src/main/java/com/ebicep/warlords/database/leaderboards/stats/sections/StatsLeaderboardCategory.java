package com.ebicep.warlords.database.leaderboards.stats.sections;

import com.ebicep.holograms.Hologram;
import com.ebicep.warlords.database.leaderboards.stats.StatsLeaderboard;
import com.ebicep.warlords.database.repositories.games.pojos.DatabaseGameBase;
import com.ebicep.warlords.database.repositories.games.pojos.DatabaseGamePlayerBase;
import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.Stats;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * <p>ALL
 * <p>Comps
 * <p>Pubs
 *
 * @deprecated Replaced by the {@code com.ebicep.warlords.leaderboards} package, which shows boards the site worker ranks. Kept until that system replaces this one; don't build on it.
 */
@Deprecated
public class StatsLeaderboardCategory<
        DatabaseGameT extends DatabaseGameBase<DatabaseGamePlayerT>,
        DatabaseGamePlayerT extends DatabaseGamePlayerBase,
        T extends Stats<DatabaseGameT, DatabaseGamePlayerT>> {

    private final Function<DatabasePlayer, T> statFunction;
    private final String categoryName;
    private final String shortName;
    private final List<StatsLeaderboard> statsLeaderboards = new ArrayList<>();
    private boolean active;

    public StatsLeaderboardCategory(Function<DatabasePlayer, T> statFunction, String categoryName, String shortName, boolean active) {
        this.statFunction = statFunction;
        this.categoryName = categoryName;
        this.shortName = shortName;
        this.active = active;
    }

    public void resetLeaderboards(PlayersCollections collection, Predicate<DatabasePlayer> externalFilter, String subTitle) {
        if (!active) {
            return;
        }
        getStatsLeaderboards().parallelStream().forEach(statsLeaderboard -> statsLeaderboard.resetHolograms(collection, externalFilter, getShortName(), subTitle));
    }

    public List<List<Hologram>> getCollectionHologramPaged(PlayersCollections collections) {
        return getStatsLeaderboards().stream()
                                     .flatMap(statsLeaderboard -> statsLeaderboard.getSortedHolograms(collections).stream())
                                     .toList();
    }

    public List<List<Hologram>> getAllHologramsPaged() {
        return getStatsLeaderboards().stream()
                                     .flatMap(statsLeaderboard -> statsLeaderboard.getSortedTimedHolograms().values().stream())
                                     .flatMap(Collection::stream)
                                     .toList();
    }

    public List<Hologram> getAllHolograms() {
        return getStatsLeaderboards().stream()
                                     .flatMap(statsLeaderboard -> statsLeaderboard.getSortedTimedHolograms().values().stream())
                                     .flatMap(Collection::stream)
                                     .flatMap(Collection::stream)
                                     .toList();
    }

    public List<StatsLeaderboard> getLeaderboards() {
        return getStatsLeaderboards();
    }

    public Function<DatabasePlayer, T> getStatFunction() {
        return statFunction;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public String getShortName() {
        return shortName;
    }

    public List<StatsLeaderboard> getStatsLeaderboards() {
        return statsLeaderboards;
    }
}
