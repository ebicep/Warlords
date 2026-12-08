package com.ebicep.warlords.pve.upgrades.arcanist.conjurer;

import com.ebicep.warlords.abilities.ContagiousFacade;
import com.ebicep.warlords.pve.upgrades.*;

public class ContagiousFacadeBranch extends AbstractUpgradeBranch<ContagiousFacade> {

    public ContagiousFacadeBranch(AbilityTree abilityTree, ContagiousFacade ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        tickDurationSlot("shieldDuration", UpgradeCategory.DURATION, "{v}s Shield Duration", ability::getShieldTickDuration, ability::setShieldTickDuration);
        addSlot("damageAbsorption", UpgradeCategory.DAMAGE, "{v}% Absorb Damage", ability.getDamageAbsorption());
        intStatSlot("stacksGranted", ability::getStacksGranted, ability::setStacksGranted);
    }
}
