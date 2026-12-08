package com.ebicep.warlords.pve.upgrades.warrior.berserker;

import com.ebicep.warlords.abilities.BloodLust;
import com.ebicep.warlords.pve.upgrades.*;

public class BloodlustBranch extends AbstractUpgradeBranch<BloodLust> {

    public BloodlustBranch(AbilityTree abilityTree, BloodLust ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        // the ability stores the percent of healing that is left, not the percent removed
        slot("aoeHealReduction", UpgradeCategory.HEALING, "{v}% AOE Healing Reduction", () -> UpgradeSlot.stat(
                () -> 100 - ability.getHealReductionPercent(),
                reduction -> ability.setHealReductionPercent(100 - reduction)
        ));
    }
}
