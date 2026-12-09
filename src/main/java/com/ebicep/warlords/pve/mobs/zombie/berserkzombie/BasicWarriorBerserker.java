package com.ebicep.warlords.pve.mobs.zombie.berserkzombie;

import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.BasicMob;
import org.bukkit.Location;

public class BasicWarriorBerserker extends AbstractBerserkZombie implements BasicMob {

    public BasicWarriorBerserker(Location spawnLocation) {
        super(
                spawnLocation,
                new BerserkerZombieWoundingStrike()
        );
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.BASIC_WARRIOR_BERSERKER;
    }
}
