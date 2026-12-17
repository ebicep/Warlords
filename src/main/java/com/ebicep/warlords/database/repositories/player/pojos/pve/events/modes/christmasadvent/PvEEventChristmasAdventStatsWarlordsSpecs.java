package com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent;

import com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.DatabaseGamePlayerPvEEventChristmasAdvent;
import com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.DatabaseGamePvEEventChristmasAdvent;
import com.ebicep.warlords.database.repositories.player.pojos.pve.events.PvEEventStatsWarlordsSpecs;

public interface PvEEventChristmasAdventStatsWarlordsSpecs<
        DatabaseGameT extends DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerT>,
        DatabaseGamePlayerT extends DatabaseGamePlayerPvEEventChristmasAdvent,
        T extends PvEEventChristmasAdventStats<DatabaseGameT, DatabaseGamePlayerT>>
        extends PvEEventStatsWarlordsSpecs<DatabaseGameT, DatabaseGamePlayerT, T> {

}
