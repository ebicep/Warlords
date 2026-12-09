package com.ebicep.warlords.pve.mobs.stray;

import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.BasicMob;
import org.bukkit.Location;

public class Stray extends AbstractMob implements BasicMob {

    public Stray(Location spawnLocation) {
        super(spawnLocation);
    }


    @Override
    public Mob getMobRegistry() {
        return Mob.STRAY;
    }

}
