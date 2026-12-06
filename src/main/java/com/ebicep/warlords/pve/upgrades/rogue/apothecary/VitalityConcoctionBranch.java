
package com.ebicep.warlords.pve.upgrades.rogue.apothecary;

import com.ebicep.warlords.abilities.VitalityConcoction;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class VitalityConcoctionBranch extends AbstractUpgradeBranch<VitalityConcoction> {

    @Override
    public void runOnce() {
        ability.multiplyTickDuration(1.5f);
    }

    public VitalityConcoctionBranch(AbilityTree abilityTree, VitalityConcoction ability) {
        super(abilityTree, ability);
    }
}
