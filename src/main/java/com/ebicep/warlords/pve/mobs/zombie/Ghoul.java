package com.ebicep.warlords.pve.mobs.zombie;

import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.BasicMob;
import org.bukkit.Location;

public class Ghoul extends AbstractMob implements BasicMob {

    public Ghoul(Location spawnLocation) {
        super(spawnLocation);
    }

    @Override
    public void onNPCCreate() {
        super.onNPCCreate();

    }

    @Override
    public Mob getMobRegistry() {
        return Mob.GHOUL;
    }

}
