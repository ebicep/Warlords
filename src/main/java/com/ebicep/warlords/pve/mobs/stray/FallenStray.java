package com.ebicep.warlords.pve.mobs.stray;

import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.IntermediateMob;
import org.bukkit.Location;

public class FallenStray extends AbstractMob implements IntermediateMob {

    public FallenStray(Location spawnLocation) {
        super(spawnLocation);
    }


    @Override
    public Mob getMobRegistry() {
        return Mob.FALLEN_STRAY;
    }

}
