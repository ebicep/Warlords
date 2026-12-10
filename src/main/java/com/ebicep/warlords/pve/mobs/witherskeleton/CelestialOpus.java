package com.ebicep.warlords.pve.mobs.witherskeleton;

import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.EliteMob;
import org.bukkit.Location;

public class CelestialOpus extends AbstractMob implements EliteMob {

    public CelestialOpus(Location spawnLocation) {
        super(spawnLocation);
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.CELESTIAL_OPUS;
    }

    @Override
    public void onSpawn(PveOption option) {
        super.onSpawn(option);
    }

}
