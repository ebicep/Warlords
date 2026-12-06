package com.ebicep.warlords.pve.upgrades.paladin.crusader;

import com.ebicep.warlords.abilities.CrusadersStrike;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class CrusadersStrikeBranch extends AbstractUpgradeBranch<CrusadersStrike> {

    int energyGiven = ability.getEnergyGiven();

    public CrusadersStrikeBranch(AbilityTree abilityTree, CrusadersStrike ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            Value.RangedValueCritable damage = ability.getDamageValues().getStrikeDamage();
            damage.min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", .25f);
            damage.max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", .25f);
            ability.setEnergyRadius(ability.getEnergyRadius() * 2);
            ability.setEnergyGiven(ability.getEnergyGiven() - 5);
            ability.setEnergyMaxAllies(ability.getEnergyMaxAllies() + 1);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.getEnergyCost().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Master Upgrade Branch", -10);
            ability.getDamageValues().getStrikeDamage().critChance().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Master Upgrade Branch", 5);
        });
    }

    @Override
    public void runOnce() {
        Value.RangedValueCritable damage = ability.getDamageValues().getStrikeDamage();
        damage.min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .3f);
        damage.max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .3f);
    }

    @Override
    protected void registerSlots() {
        damageSlot("strikeDamage", ability.getDamageValues().getStrikeDamage());
        slot("energyGiven", () -> UpgradeSlot.intStat(UpgradeCategory.ENERGIZE, "+{v} Energy Given", ability::getEnergyGiven, ability::setEnergyGiven));
    }
}
