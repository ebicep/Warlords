package com.ebicep.warlords.pve.upgrades.mage;

import com.ebicep.warlords.abilities.ArcaneShield;
import com.ebicep.warlords.pve.upgrades.*;

public class ArcaneShieldBranch extends AbstractUpgradeBranch<ArcaneShield> {

    public ArcaneShieldBranch(AbilityTree abilityTree, ArcaneShield ability) {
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
