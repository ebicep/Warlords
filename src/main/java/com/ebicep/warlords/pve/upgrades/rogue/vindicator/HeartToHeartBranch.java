package com.ebicep.warlords.pve.upgrades.rogue.vindicator;

import com.ebicep.warlords.abilities.HeartToHeart;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class HeartToHeartBranch extends AbstractUpgradeBranch<HeartToHeart> {

    public HeartToHeartBranch(AbilityTree abilityTree, HeartToHeart ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setTargetEnemies(true);
        });
    }

    @Override
    protected void registerSlots() {
        variable("passThroughDamage", () -> ability.getDamageValues().getHeartOfHeartsDamage());
    }
}
