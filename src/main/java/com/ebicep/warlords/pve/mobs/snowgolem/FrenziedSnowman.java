package com.ebicep.warlords.pve.mobs.snowgolem;

import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.AdvancedMob;
import com.ebicep.warlords.util.warlords.Utils;
import org.bukkit.Location;

public class FrenziedSnowman extends AbstractMob implements AdvancedMob {

    public FrenziedSnowman(Location spawnLocation) {
        super(spawnLocation);
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.FRENZIED_SNOWMAN;
    }

    @Override
    public double getMobScale() {
        return 0.75;
    }

    @Override
    public void onSpawn(PveOption option) {
        super.onSpawn(option);
        if (warlordsNPC.getEntity() instanceof org.bukkit.entity.Snowman snowman) {
            snowman.setDerp(true);
        }
        Utils.playGlobalSound(warlordsNPC.getLocation(), "entity.snow_golem.hurt", 2, 1.8f);
    }
}
