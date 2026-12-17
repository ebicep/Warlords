package com.ebicep.warlords.pve.bountysystem.bounties.christmasadvent;

import com.ebicep.warlords.database.repositories.events.pojos.DatabaseGameEvent;
import com.ebicep.warlords.events.player.ingame.WarlordsDamageHealingFinalEvent;
import com.ebicep.warlords.game.Game;
import com.ebicep.warlords.game.option.pve.wavedefense.events.modes.GlacialDefianceOption;
import com.ebicep.warlords.player.ingame.WarlordsNPC;
import com.ebicep.warlords.pve.bountysystem.AbstractBounty;
import com.ebicep.warlords.pve.bountysystem.Bounty;
import com.ebicep.warlords.pve.bountysystem.costs.EventCost;
import com.ebicep.warlords.pve.bountysystem.rewards.events.ChristmasAdvent2;
import com.ebicep.warlords.pve.bountysystem.trackers.TracksDuringGame;
import com.ebicep.warlords.pve.mobs.Mob;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.springframework.data.annotation.Transient;

import java.util.Objects;

public class SnowPlowI extends AbstractBounty implements TracksDuringGame, EventCost, ChristmasAdvent2 {

    @Transient
    private int newValue = 0;

    @Override
    public String getName() {
        return "Snow Plow";
    }

    @Override
    public String getDescription() {
        return "Kill " + getTarget() + " Snowmen of any kind.";
    }

    @Override
    public int getTarget() {
        return 500;
    }

    @Override
    public Bounty getBounty() {
        return Bounty.SNOW_PLOW_I;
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
        if (!event.isDead() || !Objects.equals(event.getSource().getUuid(), uuid)) {
            return;
        }
        if (!(event.getWarlordsEntity() instanceof WarlordsNPC warlordsNPC) || warlordsNPC.getMob() == null) {
            return;
        }
        Mob mob = warlordsNPC.getMob().getMobRegistry();
        if (mob == Mob.SNOWMAN || mob == Mob.FRENZIED_SNOWMAN || mob == Mob.VOLATILE_SNOWMAN || mob == Mob.ABOMINABLE_SNOWMAN) {
            newValue++;
        }
    }

}
