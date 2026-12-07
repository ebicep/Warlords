package com.ebicep.warlords.pve.upgrades.warrior.berserker;

import com.ebicep.warlords.abilities.BloodLust;
import com.ebicep.warlords.pve.upgrades.*;

public class BloodlustBranch extends AbstractUpgradeBranch<BloodLust> {

    public BloodlustBranch(AbilityTree abilityTree, BloodLust ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("healReduction", UpgradeCategory.HEALING, "-{v}% AOE Healing Reduction", () -> UpgradeSlot.stat(ability::getHealReductionPercent, ability::setHealReductionPercent));
    }
}
