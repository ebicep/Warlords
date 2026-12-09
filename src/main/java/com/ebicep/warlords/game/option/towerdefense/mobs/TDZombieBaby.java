package com.ebicep.warlords.game.option.towerdefense.mobs;

import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.BasicMob;
import net.citizensnpcs.trait.Age;
import org.bukkit.Location;

public class TDZombieBaby extends TowerDefenseMob implements BasicMob {

    public TDZombieBaby(Location spawnLocation) {
        super(spawnLocation);
    }

    @Override
    public void onNPCCreate() {
        super.onNPCCreate();
        npc.getOrAddTrait(Age.class).setAge(-24000);
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.TD_ZOMBIE_BABY;
    }

}
