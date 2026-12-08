package com.ebicep.warlords.pve.upgrades.paladin.protector;

import com.ebicep.warlords.abilities.ProtectorsStrike;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class ProtectorStrikeBranch extends AbstractUpgradeBranch<ProtectorsStrike> {

    public ProtectorStrikeBranch(AbilityTree abilityTree, ProtectorsStrike ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("strikeDamage", ability.getDamageValues().getStrikeDamage());
        addSlot("strikeCritChance", ability.getDamageValues().getStrikeDamage().critChance());
        statSlot("strikeRadius", () -> (float) ability.getStrikeRadius(), value -> ability.setStrikeRadius(value));
        intStatSlot("maxAllies", ability::getMaxAllies, ability::setMaxAllies);
    }
}
