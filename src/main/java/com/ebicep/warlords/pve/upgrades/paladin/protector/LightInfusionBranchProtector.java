package com.ebicep.warlords.pve.upgrades.paladin.protector;

import com.ebicep.warlords.abilities.LightInfusionProtector;
import com.ebicep.warlords.pve.upgrades.*;

public class LightInfusionBranchProtector extends AbstractUpgradeBranch<LightInfusionProtector> {

    public LightInfusionBranchProtector(AbilityTree abilityTree, LightInfusionProtector ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("energyGiven", UpgradeCategory.ENERGIZE, "+{v} Energy Given", () -> UpgradeSlot.intStat(ability::getEnergyGiven, ability::setEnergyGiven));
        slot("speedBuff", UpgradeCategory.SPEED, "+{v}% Speed", () -> UpgradeSlot.stat(ability::getSpeedBuff, ability::setSpeedBuff));
    }
}
