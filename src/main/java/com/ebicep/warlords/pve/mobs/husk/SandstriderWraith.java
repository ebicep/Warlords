package com.ebicep.warlords.pve.mobs.husk;

import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.BossMinionMob;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.pve.mobs.tiers.EliteMob;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;

public class SandstriderWraith extends AbstractMob implements EliteMob {

    public SandstriderWraith(Location spawnLocation) {
        super(spawnLocation);
    }

    @Override
    public void onSpawn(PveOption option) {
        super.onSpawn(option);
        EffectUtils.playFirework(warlordsNPC.getLocation(), FireworkEffect.builder()
                .withColor(Color.fromRGB(210, 195, 140))
                .with(FireworkEffect.Type.BALL)
                .build());
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.SANDSTRIDER_WRAITH;
    }
}
