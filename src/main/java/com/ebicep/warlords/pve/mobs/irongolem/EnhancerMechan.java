package com.ebicep.warlords.pve.mobs.irongolem;

import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.AdvancedMob;
import org.bukkit.Location;

public class EnhancerMechan extends AbstractMob implements AdvancedMob {

    public EnhancerMechan(Location spawnLocation) {
        super(spawnLocation);
    }


    @Override
    public Mob getMobRegistry() {
        return Mob.ENHANCER_MECHAN;
    }

}
