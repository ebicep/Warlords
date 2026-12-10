package com.ebicep.warlords.pve.mobs.husk;

import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.BossMob;
import org.bukkit.Location;

public class UndeadWarrior extends AbstractMob implements BossMob {

    public UndeadWarrior(Location spawnLocation) {
        super(spawnLocation);
    }


    @Override
    public Mob getMobRegistry() {
        return Mob.UNDEAD_WARRIOR;
    }

}
