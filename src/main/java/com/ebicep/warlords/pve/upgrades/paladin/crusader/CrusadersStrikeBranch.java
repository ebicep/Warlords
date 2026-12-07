package com.ebicep.warlords.pve.upgrades.paladin.crusader;

import com.ebicep.warlords.abilities.CrusadersStrike;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class CrusadersStrikeBranch extends AbstractUpgradeBranch<CrusadersStrike> {

    public CrusadersStrikeBranch(AbilityTree abilityTree, CrusadersStrike ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("strikeDamage", ability.getDamageValues().getStrikeDamage());
        slot("energyGiven", () -> UpgradeSlot.modifier(UpgradeCategory.ENERGIZE, "+{v} Energy Given", ability.getEnergyGiven(), FloatModifiable.ModifierType.ADDITIVE, 1));
        addSlot("strikeCritChance", ability.getDamageValues().getStrikeDamage().critChance());
        intStatSlot("energyRadius", ability::getEnergyRadius, ability::setEnergyRadius);
        intStatSlot("energyMaxAllies", ability::getEnergyMaxAllies, ability::setEnergyMaxAllies);
    }
}
