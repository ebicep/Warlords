package com.ebicep.warlords.pve.upgrades.warrior.defender;

import com.ebicep.warlords.abilities.Intervene;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class InterveneBranch extends AbstractUpgradeBranch<Intervene> {

    public InterveneBranch(AbilityTree abilityTree, Intervene ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        intStatSlot("maxTargets", ability::getMaxTargets, ability::setMaxTargets);
        // the ability stores the percent of damage that is still taken
        intStatSlot("damageTaken", ability::getDamageReduction, ability::setDamageReduction);
        statSlot("maxDamagePrevented", ability::getMaxDamagePrevented, ability::setMaxDamagePrevented);
        statSlot("radius", ability::getRadius, ability::setRadius);
        statSlot("breakRadius", ability::getBreakRadius, ability::setBreakRadius);
    }
}
