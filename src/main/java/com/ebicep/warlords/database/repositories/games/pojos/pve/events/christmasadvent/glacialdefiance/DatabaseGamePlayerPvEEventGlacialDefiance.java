package com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.glacialdefiance;

import com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.DatabaseGamePlayerPvEEventChristmasAdvent;
import com.ebicep.warlords.events.game.WarlordsGameTriggerWinEvent;
import com.ebicep.warlords.game.option.pve.wavedefense.WaveDefenseOption;
import com.ebicep.warlords.game.option.pve.wavedefense.events.EventPointsOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;

public class DatabaseGamePlayerPvEEventGlacialDefiance extends DatabaseGamePlayerPvEEventChristmasAdvent {

    public DatabaseGamePlayerPvEEventGlacialDefiance() {
    }

    public DatabaseGamePlayerPvEEventGlacialDefiance(
            WarlordsPlayer warlordsPlayer,
            WarlordsGameTriggerWinEvent gameWinEvent,
            WaveDefenseOption waveDefenseOption,
            EventPointsOption eventPointsOption,
            boolean counted
    ) {
        super(warlordsPlayer, gameWinEvent, waveDefenseOption, eventPointsOption, counted);
    }
}
