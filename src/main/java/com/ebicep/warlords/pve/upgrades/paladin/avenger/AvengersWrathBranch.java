package com.ebicep.warlords.pve.upgrades.paladin.avenger;

import com.ebicep.warlords.abilities.AvengersWrath;
import com.ebicep.warlords.pve.upgrades.*;

public class AvengersWrathBranch extends AbstractUpgradeBranch<AvengersWrath> {

    public AvengersWrathBranch(AbilityTree abilityTree, AvengersWrath ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("energyPerSecond", () -> UpgradeSlot.stat(UpgradeCategory.ENERGIZE, "+{v} Energy per Second", ability::getEnergyPerSecond, ability::setEnergyPerSecond));
        statSlot("hitRadius", ability::getHitRadius, ability::setHitRadius);
        intStatSlot("maxTargets", ability::getMaxTargets, ability::setMaxTargets);
    }
}
