package com.ebicep.warlords.pve.mobs.variants;

import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.IntermediateMob;
import org.bukkit.Location;

public class GraveKnight extends AbstractMob implements IntermediateMob {

    public GraveKnight(Location spawnLocation) {
        super(spawnLocation);
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.GRAVE_KNIGHT;
    }
}
