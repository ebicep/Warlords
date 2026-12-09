package com.ebicep.warlords.pve.mobs.slime;

import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.AdvancedMob;
import org.bukkit.Location;

public class LurkingSlime extends AbstractMob implements AdvancedMob {

    public LurkingSlime(Location spawnLocation) {
        super(spawnLocation);
    }


    @Override
    public Mob getMobRegistry() {
        return Mob.LURKING_SLIME;
    }

}
