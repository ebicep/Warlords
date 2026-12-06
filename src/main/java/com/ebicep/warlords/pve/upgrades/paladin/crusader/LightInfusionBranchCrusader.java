package com.ebicep.warlords.pve.upgrades.paladin.crusader;

import com.ebicep.warlords.abilities.LightInfusionCrusader;
import com.ebicep.warlords.pve.upgrades.*;

public class LightInfusionBranchCrusader extends AbstractUpgradeBranch<LightInfusionCrusader> {

    float speedBuff = ability.getSpeedBuff();
    int energyGiven = ability.getEnergyGiven();

    public LightInfusionBranchCrusader(AbilityTree abilityTree, LightInfusionCrusader ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setTickDuration(ability.getTickDuration() + 60);
        });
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
