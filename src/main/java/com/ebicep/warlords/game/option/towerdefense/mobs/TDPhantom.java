package com.ebicep.warlords.game.option.towerdefense.mobs;

import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.BasicMob;
import org.bukkit.Location;

public class TDPhantom extends TowerDefenseMob implements BasicMob {

    public TDPhantom(Location spawnLocation) {
        super(spawnLocation);
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.TD_PHANTOM;
    }

}
