package com.ebicep.warlords.pve.mobs.wolf;

import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.IntermediateMob;
import org.bukkit.Location;

public class Hound extends AbstractMob implements IntermediateMob {

    public Hound(Location spawnLocation) {
        super(spawnLocation);
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.HOUND;
    }

    @Override
    public void onSpawn(PveOption option) {
        super.onSpawn(option);

    }

}
