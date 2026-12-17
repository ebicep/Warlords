package com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent;

import com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.DatabaseGamePlayerPvEEventChristmasAdvent;
import com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.DatabaseGamePvEEventChristmasAdvent;
import com.ebicep.warlords.database.repositories.player.pojos.pve.events.PvEEventStatsWarlordsClasses;

public interface PvEEventChristmasAdventStatsWarlordsClasses<DatabaseGameT extends DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerT>, DatabaseGamePlayerT extends DatabaseGamePlayerPvEEventChristmasAdvent,
        T extends PvEEventChristmasAdventStats<DatabaseGameT, DatabaseGamePlayerT>,
        R extends PvEEventChristmasAdventStatsWarlordsSpecs<DatabaseGameT, DatabaseGamePlayerT, T>>
        extends PvEEventStatsWarlordsClasses<DatabaseGameT, DatabaseGamePlayerT, T, R> {

}
