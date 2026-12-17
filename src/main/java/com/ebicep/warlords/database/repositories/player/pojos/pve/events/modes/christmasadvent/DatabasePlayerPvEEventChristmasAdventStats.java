package com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent;

import com.ebicep.warlords.database.repositories.events.pojos.DatabaseGameEvent;
import com.ebicep.warlords.database.repositories.games.pojos.DatabaseGamePlayerResult;
import com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.DatabaseGamePlayerPvEEventChristmasAdvent;
import com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.DatabaseGamePvEEventChristmasAdvent;
import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.TracksAbilityStats;
import com.ebicep.warlords.database.repositories.player.pojos.TracksMultiAbilityStats;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.game.GameMode;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

public class DatabasePlayerPvEEventChristmasAdventStats implements MultiPvEEventChristmasAdventStats<
        PvEEventChristmasAdventStatsWarlordsClasses<
                DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>,
                DatabaseGamePlayerPvEEventChristmasAdvent,
                PvEEventChristmasAdventStats<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent>,
                PvEEventChristmasAdventStatsWarlordsSpecs<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent, PvEEventChristmasAdventStats<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent>>>,
        DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>,
        DatabaseGamePlayerPvEEventChristmasAdvent,
        PvEEventChristmasAdventStats<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent>,
        PvEEventChristmasAdventStatsWarlordsSpecs<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent, PvEEventChristmasAdventStats<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent>>>,
        TracksMultiAbilityStats {


    @Field("events")
    private Map<Long, DatabasePlayerPvEEventChristmasAdventDifficultyStats> eventStats = new LinkedHashMap<>();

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
        getEvent(DatabaseGameEvent.currentGameEvent.getStartDateSecond()).updateStats(databasePlayer, databaseGame, gamePlayer, multiplier, playersCollection);
    }

    public DatabasePlayerPvEEventChristmasAdventDifficultyStats getEvent(long epochSecond) {
        return eventStats.computeIfAbsent(epochSecond, k -> new DatabasePlayerPvEEventChristmasAdventDifficultyStats());
    }

    public Map<Long, DatabasePlayerPvEEventChristmasAdventDifficultyStats> getEventStats() {
        return eventStats;
    }

    @Override
    public Collection<PvEEventChristmasAdventStatsWarlordsClasses<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent, PvEEventChristmasAdventStats<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent>, PvEEventChristmasAdventStatsWarlordsSpecs<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent, PvEEventChristmasAdventStats<DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventChristmasAdvent>, DatabaseGamePlayerPvEEventChristmasAdvent>>>> getStats() {
        return eventStats.values()
                         .stream()
                         .flatMap(stats -> stats.getStats().stream())
                         .toList();
    }

    @Override
    public Collection<TracksAbilityStats> getAllAbilityStats() {
        return eventStats.values().stream().flatMap(stats -> stats.getAllAbilityStats().stream()).toList();
    }
}
