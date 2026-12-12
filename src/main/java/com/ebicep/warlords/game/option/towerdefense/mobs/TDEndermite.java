package com.ebicep.warlords.game.option.towerdefense.mobs;

import com.ebicep.warlords.game.option.towerdefense.mobs.attributes.blocking.Unblockable;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.BasicMob;
import org.bukkit.Location;

public class TDEndermite extends TowerDefenseMob implements BasicMob {

    public TDEndermite(Location spawnLocation) {
        super(spawnLocation);
        setBlockingMode(Unblockable.DEFAULT);
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.TD_ENDERMITE;
    }

}
