package com.ebicep.warlords.pve.upgrades.paladin.protector;

import com.ebicep.warlords.abilities.LightInfusionProtector;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class LightInfusionBranchProtector extends AbstractUpgradeBranch<LightInfusionProtector> {

    int energyGiven = ability.getEnergyGiven();

    public LightInfusionBranchProtector(AbilityTree abilityTree, LightInfusionProtector ability) {
        super(abilityTree, ability);

        masterUpgrade2 = masterEffect(() -> {
            ability.getCooldown().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Ornament of Darkness", 2f);
            ability.setTickDuration(ability.getTickDuration() + 180);
        });
    }

    @Override
    protected void registerSlots() {
        slot("energyGiven", () -> UpgradeSlot.intStat(UpgradeCategory.ENERGIZE, "+{v} Energy Given", ability::getEnergyGiven, ability::setEnergyGiven));
        slot("speedBuff", () -> UpgradeSlot.stat(UpgradeCategory.SPEED, "+{v}% Speed", ability::getSpeedBuff, ability::setSpeedBuff));
    }
}
