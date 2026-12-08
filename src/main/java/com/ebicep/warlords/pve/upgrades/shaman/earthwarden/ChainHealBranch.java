package com.ebicep.warlords.pve.upgrades.shaman.earthwarden;

import com.ebicep.warlords.abilities.ChainHeal;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.UpgradeSlot;

public class ChainHealBranch extends AbstractUpgradeBranch<ChainHeal> {

    public ChainHealBranch(AbilityTree abilityTree, ChainHeal ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        healingSlot("chainHealing", ability.getHealValues().getChainHealing());
        slot("castAndBounceRange", () -> UpgradeSlot.all(
                UpgradeSlot.intStat(ability::getBounceRange, ability::setBounceRange),
                UpgradeSlot.intStat(ability::getRadius, ability::setRadius)
        ));
        intStatSlot("additionalBounces", ability::getAdditionalBounces, ability::setAdditionalBounces);
    }
}
