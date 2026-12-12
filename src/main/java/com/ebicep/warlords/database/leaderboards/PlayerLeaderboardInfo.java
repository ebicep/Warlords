package com.ebicep.warlords.database.leaderboards;

import com.ebicep.holograms.Hologram;
import com.ebicep.warlords.database.leaderboards.stats.StatsLeaderboard;
import com.ebicep.warlords.database.leaderboards.stats.StatsLeaderboardManager;
import com.ebicep.warlords.database.repositories.player.PlayersCollections;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

public class PlayerLeaderboardInfo {

    @Nonnull
    private StatsLeaderboardManager.GameType statsGameType = StatsLeaderboardManager.GameType.PVE;
    private int statsCategory = 0;
    @Nonnull
    private PlayersCollections statsTime = PlayersCollections.LIFETIME;
    private List<Hologram> holograms = new ArrayList<>();
    private int page = 0;

    @Nonnull
    public StatsLeaderboardManager.GameType getStatsGameType() {
        return statsGameType;
    }

    public void setStatsGameType(@Nonnull StatsLeaderboardManager.GameType statsGameType) {
        this.statsGameType = statsGameType;
    }

    public int getStatsCategory() {
        return statsCategory;
    }

    public void setStatsCategory(int statsCategory) {
        this.statsCategory = statsCategory;
    }

    @Nonnull
    public PlayersCollections getStatsTime() {
        return statsTime;
    }

    public void setStatsTime(@Nonnull PlayersCollections statsTime) {
        this.statsTime = statsTime;
    }

    public void clearHolograms() {
        this.holograms.forEach(Hologram::deleteHologram);
        this.holograms.clear();
    }

    public void setHolograms(List<Hologram> holograms) {
        this.holograms = holograms;
    }

    public int getPage() {
        return page;
    }

    public int getPageBefore() {
        return page == 0 ? StatsLeaderboard.MAX_PAGES - 1 : page - 1;
    }

    public int getPageAfter() {
        return page + 1 == StatsLeaderboard.MAX_PAGES ? 0 : page + 1;
    }

    public String getPageRange(int page) {
        return page * StatsLeaderboard.PLAYERS_PER_PAGE + 1 + " - " + (page + 1) * StatsLeaderboard.PLAYERS_PER_PAGE;
    }

    public void setPage(int page) {
        this.page = page;
    }

}
