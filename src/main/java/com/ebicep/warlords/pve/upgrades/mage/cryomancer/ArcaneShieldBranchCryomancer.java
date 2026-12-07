package com.ebicep.warlords.pve.upgrades.mage.cryomancer;

import com.ebicep.warlords.abilities.ArcaneShieldCryomancer;
import com.ebicep.warlords.pve.upgrades.*;

public class ArcaneShieldBranchCryomancer extends AbstractUpgradeBranch<ArcaneShieldCryomancer> {

    public ArcaneShieldBranchCryomancer(AbilityTree abilityTree, ArcaneShieldCryomancer ability) {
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
