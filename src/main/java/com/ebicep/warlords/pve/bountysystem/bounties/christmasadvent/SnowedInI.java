package com.ebicep.warlords.pve.bountysystem.bounties.christmasadvent;

import com.ebicep.warlords.database.repositories.events.pojos.DatabaseGameEvent;
import com.ebicep.warlords.events.player.ingame.WarlordsDamageHealingFinalEvent;
import com.ebicep.warlords.game.Game;
import com.ebicep.warlords.game.option.pve.wavedefense.events.modes.GlacialDefianceOption;
import com.ebicep.warlords.player.ingame.WarlordsNPC;
import com.ebicep.warlords.pve.bountysystem.AbstractBounty;
import com.ebicep.warlords.pve.bountysystem.Bounty;
import com.ebicep.warlords.pve.bountysystem.costs.EventCost;
import com.ebicep.warlords.pve.bountysystem.rewards.events.ChristmasAdvent1;
import com.ebicep.warlords.pve.bountysystem.trackers.TracksDuringGame;
import com.ebicep.warlords.pve.mobs.events.christmasadvent.AbominableSnowman;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.springframework.data.annotation.Transient;

import java.util.Objects;

public class SnowedInI extends AbstractBounty implements TracksDuringGame, EventCost, ChristmasAdvent1 {

    @Transient
    private int newValue = 0;

    @Override
    public String getName() {
        return "Snowed In";
    }

    @Override
    public String getDescription() {
        return "Survive " + getTarget() + " hits from the Abominable Snowman.";
    }

    @Override
    public int getTarget() {
        return 30;
    }

    @Override
    public Bounty getBounty() {
        return Bounty.SNOWED_IN_I;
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
    public void onFinalDamageHeal(WarlordsDamageHealingFinalEvent event) {
        if (!event.isDamageInstance() || event.isDead() || !Objects.equals(event.getWarlordsEntity().getUuid(), uuid)) {
            return;
        }
        if (event.getSource() instanceof WarlordsNPC warlordsNPC && warlordsNPC.getMob() instanceof AbominableSnowman) {
            newValue++;
        }
    }

}
