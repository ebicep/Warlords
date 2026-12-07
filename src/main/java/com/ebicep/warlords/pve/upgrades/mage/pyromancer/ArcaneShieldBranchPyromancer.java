package com.ebicep.warlords.pve.upgrades.mage.pyromancer;

import com.ebicep.warlords.abilities.ArcaneShieldPyromancer;
import com.ebicep.warlords.pve.upgrades.*;

public class ArcaneShieldBranchPyromancer extends AbstractUpgradeBranch<ArcaneShieldPyromancer> {

    public ArcaneShieldBranchPyromancer(AbilityTree abilityTree, ArcaneShieldPyromancer ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("shieldPercentage", UpgradeCategory.SHIELD, "+{v}% Shield Health", () -> UpgradeSlot.stat(
                ability::getShieldPercentage,
                value -> {
                    ability.setShieldPercentage(value);
                    ability.updateCustomStats(abilityTree.getWarlordsPlayer());
                }
        ));
    }
}
