package com.ebicep.warlords.pve.mobs.bosses.bossminions;

import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.abilities.RemoveTarget;
import com.ebicep.warlords.pve.mobs.tiers.BossMinionMob;
import org.bukkit.Location;

public class NarmerAcolyte extends AbstractMob implements BossMinionMob {

    public NarmerAcolyte(Location spawnLocation) {
        super(spawnLocation,
                new RemoveTarget(AbstractAbilityBuilder.create("acolyteOfNarmerRemoveTarget").pve())
        );
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.NARMER_ACOLYTE;
    }

    @Override
    public void onSpawn(PveOption option) {
        super.onSpawn(option);

    }

}
