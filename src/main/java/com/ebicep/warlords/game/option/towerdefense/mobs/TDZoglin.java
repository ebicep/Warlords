package com.ebicep.warlords.game.option.towerdefense.mobs;

import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.BasicMob;
import org.bukkit.Location;

public class TDZoglin extends TowerDefenseMob implements BasicMob {

    public TDZoglin(Location spawnLocation) {
        super(spawnLocation);
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.TD_ZOGLIN;
    }

}
