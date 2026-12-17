package com.ebicep.warlords.pve.bountysystem.bounties.christmasadvent;

import com.ebicep.warlords.database.repositories.events.pojos.DatabaseGameEvent;
import com.ebicep.warlords.events.player.ingame.WarlordsDeathEvent;
import com.ebicep.warlords.game.Game;
import com.ebicep.warlords.game.option.pve.wavedefense.events.modes.GlacialDefianceOption;
import com.ebicep.warlords.player.ingame.WarlordsNPC;
import com.ebicep.warlords.pve.bountysystem.AbstractBounty;
import com.ebicep.warlords.pve.bountysystem.Bounty;
import com.ebicep.warlords.pve.bountysystem.costs.EventCost;
import com.ebicep.warlords.pve.bountysystem.rewards.events.ChristmasAdvent1;
import com.ebicep.warlords.pve.bountysystem.trackers.TracksDuringGame;
import com.ebicep.warlords.pve.mobs.snowgolem.FrenziedSnowman;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.springframework.data.annotation.Transient;

import java.util.Objects;

public class BrainFreezeI extends AbstractBounty implements TracksDuringGame, EventCost, ChristmasAdvent1 {

    @Transient
    private int newValue = 0;

    @Override
    public String getName() {
        return "Brain Freeze";
    }

    @Override
    public String getDescription() {
        return "Defeat " + getTarget() + " Frenzied Snowmen.";
    }

    @Override
    public int getTarget() {
        return 50;
    }

    @Override
    public Bounty getBounty() {
        return Bounty.BRAIN_FREEZE_I;
    }

    @Override
    public boolean trackGame(Game game) {
        return DatabaseGameEvent.eventIsActive() && game.getOptions().stream().anyMatch(option -> option instanceof GlacialDefianceOption);
    }

    @Override
    public void reset() {
        newValue = 0;
    }

    @Override
    public long getNewValue() {
        return newValue;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKill(WarlordsDeathEvent event) {
        if (event.getKiller() == null) {
            return;
        }
        if (!Objects.equals(event.getKiller().getUuid(), uuid)) {
            return;
        }
        if (event.getWarlordsEntity() instanceof WarlordsNPC warlordsNPC &&
                warlordsNPC.getMob() instanceof FrenziedSnowman &&
                warlordsNPC.getGame().getPlayers().containsKey(uuid)
        ) {
            newValue++;
        }
    }

}
