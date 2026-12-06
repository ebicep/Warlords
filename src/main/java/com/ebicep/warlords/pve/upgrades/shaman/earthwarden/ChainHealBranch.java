package com.ebicep.warlords.pve.upgrades.shaman.earthwarden;

import com.ebicep.warlords.abilities.ChainHeal;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class ChainHealBranch extends AbstractUpgradeBranch<ChainHeal> {

    public ChainHealBranch(AbilityTree abilityTree, ChainHeal ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setBounceRange(ability.getBounceRange() + 5);
            ability.setRadius(ability.getRadius() + 5);
            ability.setAdditionalBounces(ability.getAdditionalBounces() + 1);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.setBounceRange(ability.getBounceRange() + 5);
            ability.setRadius(ability.getRadius() + 5);
            ability.setAdditionalBounces(ability.getAdditionalBounces() + 2);
        });
    }

    @Override
    protected void registerSlots() {
        healingSlot("chainHealing", ability.getHealValues().getChainHealing());
    }
}
