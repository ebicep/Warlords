package com.ebicep.warlords.pve.upgrades.paladin.avenger;

import com.ebicep.warlords.abilities.LightInfusionAvenger;
import com.ebicep.warlords.pve.upgrades.*;

public class LightInfusionBranchAvenger extends AbstractUpgradeBranch<LightInfusionAvenger> {

    public LightInfusionBranchAvenger(AbilityTree abilityTree, LightInfusionAvenger ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("energyGiven", () -> UpgradeSlot.intStat(UpgradeCategory.ENERGIZE, "+{v} Energy Given", ability::getEnergyGiven, ability::setEnergyGiven));
        slot("speedBuff", () -> UpgradeSlot.stat(UpgradeCategory.SPEED, "+{v}% Speed", ability::getSpeedBuff, ability::setSpeedBuff));
    }
}
