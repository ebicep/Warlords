package com.ebicep.warlords.pve.upgrades.paladin.crusader;

import com.ebicep.warlords.abilities.CrusadersStrike;
import com.ebicep.warlords.pve.upgrades.*;

public class CrusadersStrikeBranch extends AbstractUpgradeBranch<CrusadersStrike> {

    public CrusadersStrikeBranch(AbilityTree abilityTree, CrusadersStrike ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("strikeDamage", ability.getDamageValues().getStrikeDamage());
        slot("energyGiven", () -> UpgradeSlot.intStat(UpgradeCategory.ENERGIZE, "+{v} Energy Given", ability::getEnergyGiven, ability::setEnergyGiven));
        addSlot("strikeCritChance", ability.getDamageValues().getStrikeDamage().critChance());
        intStatSlot("energyRadius", ability::getEnergyRadius, ability::setEnergyRadius);
        intStatSlot("energyMaxAllies", ability::getEnergyMaxAllies, ability::setEnergyMaxAllies);
    }
}
