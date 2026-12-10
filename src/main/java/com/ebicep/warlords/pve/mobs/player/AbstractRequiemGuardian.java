package com.ebicep.warlords.pve.mobs.player;

import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.flags.NoTarget;
import com.ebicep.warlords.pve.mobs.flags.NoTargetAbilities;
import com.ebicep.warlords.pve.mobs.tiers.PlayerMob;
import org.bukkit.Location;

public abstract class AbstractRequiemGuardian extends AbstractMob implements PlayerMob, NoTarget, NoTargetAbilities {

    public AbstractRequiemGuardian(Location spawnLocation) {
        super(spawnLocation);
    }

    @Override
    public void giveGoals() {
    }

    @Override
    public double getDefaultAttackRange() {
        return 0;
    }

    @Override
    public void whileAlive(int ticksElapsed, PveOption option) {
        if (warlordsNPC == null || warlordsNPC.isDead() || !warlordsNPC.isActive()) {
            return;
        }
        if (ticksElapsed > 0 && ticksElapsed % getPulseIntervalTicks() == 0) {
            pulse();
        }
    }

    protected abstract int getPulseIntervalTicks();

    protected abstract void pulse();
}
