package com.ebicep.warlords.pve.mobs.zombie;

import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.BasicMob;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.LivingEntity;

public class ZombieLancer extends AbstractMob implements BasicMob {

    public ZombieLancer(Location spawnLocation) {
        super(spawnLocation);
    }


    @Override
    public Mob getMobRegistry() {
        return Mob.ZOMBIE_LANCER;
    }

    @Override
    public void onSpawn(PveOption option) {
        super.onSpawn(option);
    }

}
