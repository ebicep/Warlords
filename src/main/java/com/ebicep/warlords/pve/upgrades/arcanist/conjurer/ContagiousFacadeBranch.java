package com.ebicep.warlords.pve.upgrades.arcanist.conjurer;

import com.ebicep.warlords.abilities.ContagiousFacade;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class ContagiousFacadeBranch extends AbstractUpgradeBranch<ContagiousFacade> {

    public ContagiousFacadeBranch(AbilityTree abilityTree, ContagiousFacade ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        tickDurationSlot("shieldDuration", UpgradeCategory.DURATION, "+{v}s Shield Duration", ability::getShieldTickDuration, ability::setShieldTickDuration);
        slot("damageAbsorption", UpgradeCategory.DAMAGE, "+{v}% Absorb Damage", () -> UpgradeSlot.modifier(ability.getDamageAbsorption(), FloatModifiable.ModifierType.ADDITIVE, 1));
        intStatSlot("stacksGranted", ability::getStacksGranted, ability::setStacksGranted);
    }
}
