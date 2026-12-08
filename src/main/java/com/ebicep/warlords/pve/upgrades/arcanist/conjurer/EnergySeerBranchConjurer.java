package com.ebicep.warlords.pve.upgrades.arcanist.conjurer;

import com.ebicep.warlords.abilities.EnergySeerConjurer;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class EnergySeerBranchConjurer extends AbstractUpgradeBranch<EnergySeerConjurer> {

    public EnergySeerBranchConjurer(AbilityTree abilityTree, EnergySeerConjurer ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        intStatSlot("energyPerSecondDecrease", ability::getEpsDecrease, ability::setEpsDecrease);
        intStatSlot("energyRestore", ability::getEnergyRestore, ability::setEnergyRestore);
        intStatSlot("damageIncrease", ability::getDamageIncrease, ability::setDamageIncrease);
    }
}
