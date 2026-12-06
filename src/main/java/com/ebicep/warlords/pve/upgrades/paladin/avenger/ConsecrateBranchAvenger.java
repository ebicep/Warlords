package com.ebicep.warlords.pve.upgrades.paladin.avenger;

import com.ebicep.warlords.abilities.ConsecrateAvenger;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.paladin.AbstractConsecrateBranch;

public class ConsecrateBranchAvenger extends AbstractConsecrateBranch<ConsecrateAvenger> {

    public ConsecrateBranchAvenger(AbilityTree abilityTree, ConsecrateAvenger ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        super.registerSlots();
        intStatSlot("strikeDamageBoost", ability::getStrikeDamageBoost, ability::setStrikeDamageBoost);
    }
}
