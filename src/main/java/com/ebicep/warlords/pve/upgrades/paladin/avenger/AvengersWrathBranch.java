package com.ebicep.warlords.pve.upgrades.paladin.avenger;

import com.ebicep.warlords.abilities.AvengersWrath;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class AvengersWrathBranch extends AbstractUpgradeBranch<AvengersWrath> {

    float energyPerSecond = ability.getEnergyPerSecond();

    public AvengersWrathBranch(AbilityTree abilityTree, AvengersWrath ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setHitRadius(ability.getHitRadius() * 2);
            ability.setMaxTargets(ability.getMaxTargets() + 3);
            ability.getCooldown().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Avenger's Armageddon", 0.8f);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.getCooldown().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Avenger's Vexation", 0.8f);
        });
    }

    @Override
    protected void registerSlots() {
        slot("energyPerSecond", () -> UpgradeSlot.stat(UpgradeCategory.ENERGIZE, "+{v} Energy per Second", ability::getEnergyPerSecond, ability::setEnergyPerSecond));
    }
}
