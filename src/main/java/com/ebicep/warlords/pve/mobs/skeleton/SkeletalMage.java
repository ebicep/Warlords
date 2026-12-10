package com.ebicep.warlords.pve.mobs.skeleton;

import com.ebicep.warlords.abilities.Fireball;
import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.BasicMob;
import org.bukkit.Location;

public class SkeletalMage extends AbstractMob implements BasicMob {

    public SkeletalMage(Location spawnLocation) {
        super(
                spawnLocation,
                new Fireball(AbstractAbilityBuilder.create("skeletalMageFireball").pve())
        );
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.SKELETAL_MAGE;
    }

    @Override
    public void onSpawn(PveOption option) {
        super.onSpawn(option);

    }

}
