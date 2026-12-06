package com.ebicep.warlords.pve.upgrades.paladin.avenger;

import com.ebicep.warlords.abilities.LightInfusionAvenger;
import com.ebicep.warlords.pve.upgrades.*;

public class LightInfusionBranchAvenger extends AbstractUpgradeBranch<LightInfusionAvenger> {

    float speedBuff = ability.getSpeedBuff();
    int energyGiven = ability.getEnergyGiven();

    public LightInfusionBranchAvenger(AbilityTree abilityTree, LightInfusionAvenger ability) {
        super(abilityTree, ability);

        masterUpgrade2 = masterEffect(() -> {
            ability.setTickDuration(ability.getTickDuration() + 40);
        });
    }

    @Override
    protected void registerSlots() {
        slot("energyGiven", () -> UpgradeSlot.intStat(UpgradeCategory.ENERGIZE, "+{v} Energy Given", ability::getEnergyGiven, ability::setEnergyGiven));
        slot("speedBuff", () -> UpgradeSlot.stat(UpgradeCategory.SPEED, "+{v}% Speed", ability::getSpeedBuff, ability::setSpeedBuff));
    }
}
