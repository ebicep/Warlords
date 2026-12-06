package com.ebicep.warlords.pve.upgrades.mage.pyromancer;

import com.ebicep.warlords.abilities.ArcaneShieldPyromancer;
import com.ebicep.warlords.pve.upgrades.*;

public class ArcaneShieldBranchPyromancer extends AbstractUpgradeBranch<ArcaneShieldPyromancer> {

    public ArcaneShieldBranchPyromancer(AbilityTree abilityTree, ArcaneShieldPyromancer ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("shieldPercentage", () -> UpgradeSlot.stat(
                UpgradeCategory.SHIELD,
                "+{v}% Shield Health",
                ability::getShieldPercentage,
                value -> {
                    ability.setShieldPercentage(value);
                    ability.updateCustomStats(abilityTree.getWarlordsPlayer());
                }
        ));
    }
}
