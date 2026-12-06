package com.ebicep.warlords.pve.upgrades.warrior.berserker;

import com.ebicep.warlords.abilities.BloodLust;
import com.ebicep.warlords.pve.upgrades.*;

public class BloodlustBranch extends AbstractUpgradeBranch<BloodLust> {

    public BloodlustBranch(AbilityTree abilityTree, BloodLust ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("healReduction", () -> UpgradeSlot.stat(UpgradeCategory.HEALING, "-{v}% AOE Healing Reduction", ability::getHealReductionPercent, ability::setHealReductionPercent));
    }
}
