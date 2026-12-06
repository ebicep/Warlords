package com.ebicep.warlords.pve.upgrades.paladin.protector;

import com.ebicep.warlords.abilities.LightInfusionProtector;
import com.ebicep.warlords.pve.upgrades.*;

public class LightInfusionBranchProtector extends AbstractUpgradeBranch<LightInfusionProtector> {

    public LightInfusionBranchProtector(AbilityTree abilityTree, LightInfusionProtector ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("energyGiven", () -> UpgradeSlot.intStat(UpgradeCategory.ENERGIZE, "+{v} Energy Given", ability::getEnergyGiven, ability::setEnergyGiven));
        slot("speedBuff", () -> UpgradeSlot.stat(UpgradeCategory.SPEED, "+{v}% Speed", ability::getSpeedBuff, ability::setSpeedBuff));
    }
}
