package com.ebicep.warlords.pve.mobs.zombie;

import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.IntermediateMob;
import org.bukkit.Location;

public class WanderKnights extends AbstractMob implements IntermediateMob {

    public WanderKnights(Location spawnLocation) {
        super(spawnLocation);
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.WANDER_KNIGHTS;
    }

    @Override
    public void onSpawn(PveOption option) {
        super.onSpawn(option);
    }

}
