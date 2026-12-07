package com.ebicep.warlords.pve.upgrades.paladin.crusader;

import com.ebicep.warlords.abilities.LightInfusionCrusader;
import com.ebicep.warlords.pve.upgrades.*;

public class LightInfusionBranchCrusader extends AbstractUpgradeBranch<LightInfusionCrusader> {

    public LightInfusionBranchCrusader(AbilityTree abilityTree, LightInfusionCrusader ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("energyGiven", UpgradeCategory.ENERGIZE, "+{v} Energy Given", () -> UpgradeSlot.intStat(ability::getEnergyGiven, ability::setEnergyGiven));
        slot("speedBuff", UpgradeCategory.SPEED, "+{v}% Speed", () -> UpgradeSlot.stat(ability::getSpeedBuff, ability::setSpeedBuff));
    }
}
