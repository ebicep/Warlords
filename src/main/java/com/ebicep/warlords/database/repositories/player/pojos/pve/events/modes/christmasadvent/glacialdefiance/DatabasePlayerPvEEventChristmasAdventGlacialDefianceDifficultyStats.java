package com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent.glacialdefiance;

import com.ebicep.warlords.abilities.internal.Ability;
import com.ebicep.warlords.abilities.internal.AbstractAbilityStats;
import com.ebicep.warlords.database.repositories.games.pojos.DatabaseGamePlayerResult;
import com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.glacialdefiance.DatabaseGamePlayerPvEEventGlacialDefiance;
import com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.glacialdefiance.DatabaseGamePvEEventGlacialDefiance;
import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.TracksAbilityStats;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.game.GameMode;
import com.ebicep.warlords.util.chat.ChatUtils;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public class DatabasePlayerPvEEventChristmasAdventGlacialDefianceDifficultyStats implements MultiPvEEventChristmasAdventGlacialDefianceStats, TracksAbilityStats {

    @Field("player_count_stats")
    private Map<Integer, DatabasePlayerPvEEventChristmasAdventGlacialDefiancePlayerCountStats> playerCountStats = new LinkedHashMap<>() {{
        put(1, new DatabasePlayerPvEEventChristmasAdventGlacialDefiancePlayerCountStats());
        put(2, new DatabasePlayerPvEEventChristmasAdventGlacialDefiancePlayerCountStats());
        put(3, new DatabasePlayerPvEEventChristmasAdventGlacialDefiancePlayerCountStats());
        put(4, new DatabasePlayerPvEEventChristmasAdventGlacialDefiancePlayerCountStats());
    }};
    @Field("ability_stats")
    private Map<Ability<?>, AbstractAbilityStats<?, ?>> abilityStats = new HashMap<>();

    @Override
    public Map<Ability<?>, AbstractAbilityStats<?, ?>> getAbilityStats() {
        return abilityStats;
    }

    public DatabasePlayerPvEEventChristmasAdventGlacialDefianceDifficultyStats() {
    }

    @Override
    public void updateStats(
            DatabasePlayer databasePlayer,
            DatabaseGamePvEEventGlacialDefiance databaseGame,
            GameMode gameMode,
            DatabaseGamePlayerPvEEventGlacialDefiance gamePlayer,
            DatabaseGamePlayerResult result,
            int multiplier,
            PlayersCollections playersCollection
    ) {
        int playerCount = databaseGame.getBasePlayers().size();
        DatabasePlayerPvEEventChristmasAdventGlacialDefiancePlayerCountStats countStats = this.getPlayerCountStats(playerCount);
        if (countStats != null) {
            countStats.updateStats(databasePlayer, databaseGame, gamePlayer, multiplier, playersCollection);
        } else {
            ChatUtils.MessageType.GAME_SERVICE.sendErrorMessage("Invalid player count = " + playerCount);
        }
        updateAbilityStats(gamePlayer, multiplier);
    }

    public DatabasePlayerPvEEventChristmasAdventGlacialDefiancePlayerCountStats getPlayerCountStats(int playerCount) {
        if (playerCount < 1) {
            return null;
        }
        return playerCountStats.computeIfAbsent(playerCount, k -> new DatabasePlayerPvEEventChristmasAdventGlacialDefiancePlayerCountStats());
    }

    @Override
    public Collection<PvEEventChristmasAdventGlacialDefianceStatsWarlordsClasses> getStats() {
        return playerCountStats.values()
                               .stream()
                               .map(PvEEventChristmasAdventGlacialDefianceStatsWarlordsClasses.class::cast)
                               .toList();
    }
}
