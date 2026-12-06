package com.ebicep.warlords.pve.mobs.snowgolem;

import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.IntermediateMob;
import com.ebicep.warlords.util.warlords.Utils;
import org.bukkit.Location;

public class Snowman extends AbstractMob implements IntermediateMob {

    public Snowman(Location spawnLocation) {
        super(
                spawnLocation,
                "Snowman",
                4500,
                0.2f,
                10,
                0,
                0,
                new SnowballBarrage()
        );
    }

    public Snowman(
            Location spawnLocation,
            String name,
            int maxHealth,
            float walkSpeed,
            float damageResistance,
            float minMeleeDamage,
            float maxMeleeDamage
    ) {
        super(
                spawnLocation,
                name,
                maxHealth,
                walkSpeed,
                damageResistance,
                minMeleeDamage,
                maxMeleeDamage,
                new SnowballBarrage()
        );
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.SNOWMAN;
    }

    @Override
    public void onSpawn(PveOption option) {
        super.onSpawn(option);
        Utils.playGlobalSound(warlordsNPC.getLocation(), "block.snow.place", 2, 0.5f);
    }
}
