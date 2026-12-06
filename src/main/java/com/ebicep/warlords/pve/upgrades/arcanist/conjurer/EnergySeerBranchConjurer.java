package com.ebicep.warlords.pve.upgrades.arcanist.conjurer;

import com.ebicep.warlords.abilities.EnergySeerConjurer;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class EnergySeerBranchConjurer extends AbstractUpgradeBranch<EnergySeerConjurer> {

    public EnergySeerBranchConjurer(AbilityTree abilityTree, EnergySeerConjurer ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setEpsDecrease(0);
            ability.setDamageIncrease(ability.getDamageIncrease() + 20);
            ability.setEnergyRestore(ability.getEnergyRestore() + 40);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.setEpsDecrease(0);
            ability.setTickDuration(ability.getTickDuration() + 100);
        });
    }
}
