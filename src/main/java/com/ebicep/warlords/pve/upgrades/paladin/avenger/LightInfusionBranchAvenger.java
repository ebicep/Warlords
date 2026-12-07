package com.ebicep.warlords.pve.upgrades.paladin.avenger;

import com.ebicep.warlords.abilities.LightInfusionAvenger;
import com.ebicep.warlords.pve.upgrades.*;

public class LightInfusionBranchAvenger extends AbstractUpgradeBranch<LightInfusionAvenger> {

    public LightInfusionBranchAvenger(AbilityTree abilityTree, LightInfusionAvenger ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("energyGiven", UpgradeCategory.ENERGIZE, "+{v} Energy Given", () -> UpgradeSlot.intStat(ability::getEnergyGiven, ability::setEnergyGiven));
        slot("speedBuff", UpgradeCategory.SPEED, "+{v}% Speed", () -> UpgradeSlot.stat(ability::getSpeedBuff, ability::setSpeedBuff));
    }
}
