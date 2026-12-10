package com.ebicep.warlords.pve.mobs.vindicator;

import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.creaking.SovereignGuardian;
import com.ebicep.warlords.pve.mobs.tiers.EliteMob;
import org.bukkit.Location;

public class AncientDynasty extends AbstractMob implements EliteMob {

    public AncientDynasty(Location spawnLocation) {
        super(spawnLocation);
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.ANCIENT_DYNASTY;
    }
}
