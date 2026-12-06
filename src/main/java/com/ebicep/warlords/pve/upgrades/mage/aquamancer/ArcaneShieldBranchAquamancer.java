package com.ebicep.warlords.pve.upgrades.mage.aquamancer;

import com.ebicep.warlords.abilities.ArcaneShieldAquamancer;
import com.ebicep.warlords.pve.upgrades.*;

public class ArcaneShieldBranchAquamancer extends AbstractUpgradeBranch<ArcaneShieldAquamancer> {

    public ArcaneShieldBranchAquamancer(AbilityTree abilityTree, ArcaneShieldAquamancer ability) {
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
