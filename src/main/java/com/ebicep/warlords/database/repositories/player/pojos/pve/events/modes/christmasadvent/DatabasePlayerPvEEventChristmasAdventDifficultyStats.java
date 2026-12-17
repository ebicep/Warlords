package com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent;

import com.ebicep.warlords.database.repositories.games.pojos.DatabaseGamePlayerResult;
import com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.DatabaseGamePlayerPvEEventChristmasAdvent;
import com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.DatabaseGamePvEEventChristmasAdvent;
import com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.glacialdefiance.DatabaseGamePlayerPvEEventGlacialDefiance;
import com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.glacialdefiance.DatabaseGamePvEEventGlacialDefiance;
import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.TracksAbilityStats;
import com.ebicep.warlords.database.repositories.player.pojos.TracksMultiAbilityStats;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.database.repositories.player.pojos.pve.events.EventMode;
import com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent.glacialdefiance.DatabasePlayerPvEEventChristmasAdventGlacialDefianceDifficultyStats;
import com.ebicep.warlords.game.GameMode;
import com.ebicep.warlords.pve.bountysystem.AbstractBounty;
import com.ebicep.warlords.pve.bountysystem.Bounty;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.*;
import java.util.stream.Stream;

public class DatabasePlayerPvEEventChristmasAdventDifficultyStats implements MultiPvEEventChristmasAdventStats<
        PvEEventChristmasAdventStatsWarlordsClasses<
                DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>,
                DatabaseGamePlayerPvEEventChristmasAdvent,
                PvEEventChristmasAdventStats<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent>,
                PvEEventChristmasAdventStatsWarlordsSpecs<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent, PvEEventChristmasAdventStats<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent>>>,
        DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>,
        DatabaseGamePlayerPvEEventChristmasAdvent,
        PvEEventChristmasAdventStats<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent>,
        PvEEventChristmasAdventStatsWarlordsSpecs<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent,
                PvEEventChristmasAdventStats<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent>>>,
        EventMode,
        TracksMultiAbilityStats {

    @Field("glacial_defiance_stats")
    private DatabasePlayerPvEEventChristmasAdventGlacialDefianceDifficultyStats glacialDefianceStats = new DatabasePlayerPvEEventChristmasAdventGlacialDefianceDifficultyStats();
    @Field("event_points_spent")
    private long eventPointsSpent;
    @Field("rewards_purchased")
    private Map<String, Long> rewardsPurchased = new LinkedHashMap<>();
    @Field("completed_bounties")
    private Map<Bounty, Long> completedBounties = new HashMap<>();
    @Field("bounties_completed")
    private int bountiesCompleted = 0;
    @Field("active_bounties")
    private List<AbstractBounty> activeBounties = new ArrayList<>();

    @Override
    public long getEventPointsSpent() {
        return eventPointsSpent;
    }

    @Override
    public void addEventPointsSpent(long eventPointsSpent) {
        this.eventPointsSpent += eventPointsSpent;
    }

    @Override
    public Map<String, Long> getRewardsPurchased() {
        return rewardsPurchased;
    }

    @Override
    public int getEventPlays() {
        return glacialDefianceStats.getPlays();
    }

    @Override
    public Map<Bounty, Long> getCompletedBounties() {
        return completedBounties;
    }

    @Override
    public int getBountiesCompleted() {
        return bountiesCompleted;
    }

    @Override
    public void addBountiesCompleted() {
        this.bountiesCompleted++;
    }

    @Override
    public List<AbstractBounty> getActiveEventBounties() {
        return activeBounties;
    }

    public DatabasePlayerPvEEventChristmasAdventDifficultyStats() {
    }

    @Override
    public void updateStats(
            DatabasePlayer databasePlayer,
            DatabaseGamePvEEventChristmasAdvent databaseGame,
            GameMode gameMode,
            DatabaseGamePlayerPvEEventChristmasAdvent gamePlayer,
            DatabaseGamePlayerResult result,
            int multiplier,
            PlayersCollections playersCollection
    ) {
        if (databaseGame instanceof DatabaseGamePvEEventGlacialDefiance databaseGamePvEEventGlacialDefiance &&
                gamePlayer instanceof DatabaseGamePlayerPvEEventGlacialDefiance databaseGamePlayerPvEEventChristmasAdvent
        ) {
            this.glacialDefianceStats.updateStats(databasePlayer,
                    databaseGamePvEEventGlacialDefiance,
                    gameMode,
                    databaseGamePlayerPvEEventChristmasAdvent,
                    result,
                    multiplier,
                    playersCollection
            );
        }
    }

    public DatabasePlayerPvEEventChristmasAdventGlacialDefianceDifficultyStats getGlacialDefianceStats() {
        return glacialDefianceStats;
    }


    @Override
    public Collection<PvEEventChristmasAdventStatsWarlordsClasses<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent, PvEEventChristmasAdventStats<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent>, PvEEventChristmasAdventStatsWarlordsSpecs<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent, PvEEventChristmasAdventStats<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent>>>> getStats() {
        return Stream.of(glacialDefianceStats)
                     .flatMap(s -> s.getStats()
                                    .stream()
                                    .map(ss -> (PvEEventChristmasAdventStatsWarlordsClasses<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent, PvEEventChristmasAdventStats<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent>, PvEEventChristmasAdventStatsWarlordsSpecs<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent, PvEEventChristmasAdventStats<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent>>>) (Object) ss)
                     )
                     .toList();
    }

    @Override
    public long getEventPointsCumulative() {
        return MultiPvEEventChristmasAdventStats.super.getEventPointsCumulative();
    }

    @Override
    public Collection<TracksAbilityStats> getAllAbilityStats() {
        return List.of(glacialDefianceStats);
    }
}
