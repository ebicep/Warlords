package com.ebicep.warlords.game.option.towerdefense.mobs;

import com.ebicep.warlords.game.option.towerdefense.mobs.attributes.blocking.Unblockable;
import com.ebicep.warlords.game.option.towerdefense.mobs.attributes.type.AirType;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.BasicMob;
import org.bukkit.Location;

public class TDSilverfish extends TowerDefenseMob implements BasicMob {

    public TDSilverfish(Location spawnLocation) {
        super(spawnLocation);
        setMobType(AirType.DEFAULT);
        setBlockingMode(Unblockable.DEFAULT);
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.TD_SILVERFISH;
    }

}
