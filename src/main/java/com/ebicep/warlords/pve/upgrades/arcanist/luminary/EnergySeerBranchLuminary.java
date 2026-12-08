package com.ebicep.warlords.pve.upgrades.arcanist.luminary;

import com.ebicep.warlords.abilities.EnergySeerLuminary;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class EnergySeerBranchLuminary extends AbstractUpgradeBranch<EnergySeerLuminary> {

    public EnergySeerBranchLuminary(AbilityTree abilityTree, EnergySeerLuminary ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        intStatSlot("energyPerSecondDecrease", ability::getEpsDecrease, ability::setEpsDecrease);
        intStatSlot("energyRestore", ability::getEnergyRestore, ability::setEnergyRestore);
        intStatSlot("healingIncrease", ability::getHealingIncrease, ability::setHealingIncrease);
    }
}
