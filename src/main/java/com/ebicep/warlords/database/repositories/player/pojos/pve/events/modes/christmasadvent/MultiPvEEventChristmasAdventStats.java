package com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent;

import com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.DatabaseGamePlayerPvEEventChristmasAdvent;
import com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.DatabaseGamePvEEventChristmasAdvent;
import com.ebicep.warlords.database.repositories.player.pojos.pve.events.MultiPvEEventStats;

public interface MultiPvEEventChristmasAdventStats<
        StatsWarlordsClassesT extends PvEEventChristmasAdventStatsWarlordsClasses<DatabaseGameT, DatabaseGamePlayerT, StatsT, SpecsT>,
        DatabaseGameT extends DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerT>,
        DatabaseGamePlayerT extends DatabaseGamePlayerPvEEventChristmasAdvent,
        StatsT extends PvEEventChristmasAdventStats<DatabaseGameT, DatabaseGamePlayerT>,
        SpecsT extends PvEEventChristmasAdventStatsWarlordsSpecs<DatabaseGameT, DatabaseGamePlayerT, StatsT>>
        extends MultiPvEEventStats<StatsWarlordsClassesT, DatabaseGameT, DatabaseGamePlayerT, StatsT, SpecsT>,
        PvEEventChristmasAdventStats<DatabaseGameT, DatabaseGamePlayerT> {

}
