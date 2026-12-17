package com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent.glacialdefiance;

import com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.glacialdefiance.DatabaseGamePlayerPvEEventGlacialDefiance;
import com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.glacialdefiance.DatabaseGamePvEEventGlacialDefiance;
import com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent.MultiPvEEventChristmasAdventStats;

public interface MultiPvEEventChristmasAdventGlacialDefianceStats extends MultiPvEEventChristmasAdventStats<
        PvEEventChristmasAdventGlacialDefianceStatsWarlordsClasses,
        DatabaseGamePvEEventGlacialDefiance,
        DatabaseGamePlayerPvEEventGlacialDefiance,
        PvEEventChristmasAdventGlacialDefianceStats,
        PvEEventChristmasAdventGlacialDefianceStatsWarlordsSpecs>,
        PvEEventChristmasAdventGlacialDefianceStats {

    @Override
    default int getHighestWaveCleared() {
        return getStat(PvEEventChristmasAdventGlacialDefianceStats::getHighestWaveCleared, Math::max, 0);
    }

    @Override
    default int getTotalWavesCleared() {
        return getStat(PvEEventChristmasAdventGlacialDefianceStats::getTotalWavesCleared, Integer::sum, 0);
    }

}
        
