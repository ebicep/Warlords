package com.ebicep.warlords.pve.bountysystem.bounties.christmasadvent;

import com.ebicep.warlords.database.repositories.events.pojos.DatabaseGameEvent;
import com.ebicep.warlords.events.game.WarlordsGameTriggerWinEvent;
import com.ebicep.warlords.game.Game;
import com.ebicep.warlords.game.option.pve.wavedefense.events.modes.GlacialDefianceOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.pve.bountysystem.AbstractBounty;
import com.ebicep.warlords.pve.bountysystem.Bounty;
import com.ebicep.warlords.pve.bountysystem.BountyUtils;
import com.ebicep.warlords.pve.bountysystem.costs.EventCost;
import com.ebicep.warlords.pve.bountysystem.rewards.events.ChristmasAdvent2;
import com.ebicep.warlords.pve.bountysystem.trackers.TracksPostGame;

public class GlacialFlawlessI extends AbstractBounty implements TracksPostGame, EventCost, ChristmasAdvent2 {

    @Override
    public String getName() {
        return "Glacial Flawless";
    }

    @Override
    public String getDescription() {
        return "Complete Glacial Defiance " + getTarget() + " times without dying.";
    }

    @Override
    public int getTarget() {
        return 5;
    }

    @Override
    public Bounty getBounty() {
        return Bounty.GLACIAL_FLAWLESS_I;
    }

    @Override
    public void onGameEnd(Game game, WarlordsPlayer warlordsPlayer, WarlordsGameTriggerWinEvent gameWinEvent) {
        if (!DatabaseGameEvent.eventIsActive()) {
            return;
        }
        if (BountyUtils.lostGame(gameWinEvent)) {
            return;
        }
        BountyUtils.getOptionFromGame(game, GlacialDefianceOption.class).ifPresent(option -> {
            if (warlordsPlayer.getMinuteStats().total().getDeaths() == 0) {
                value++;
            }
        });
    }

}
