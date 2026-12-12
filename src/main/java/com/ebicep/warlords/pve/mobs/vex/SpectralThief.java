package com.ebicep.warlords.pve.mobs.vex;

import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.EliteMob;
import org.bukkit.Location;

public class SpectralThief extends AbstractMob implements EliteMob {

    public SpectralThief(Location spawnLocation) {
        super(spawnLocation);
    }


    @Override
    public Mob getMobRegistry() {
        return Mob.SPECTRAL_THIEF;
    }

}
