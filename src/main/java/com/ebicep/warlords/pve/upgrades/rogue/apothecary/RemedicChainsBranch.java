package com.ebicep.warlords.pve.upgrades.rogue.apothecary;

import com.ebicep.warlords.abilities.RemedicChains;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class RemedicChainsBranch extends AbstractUpgradeBranch<RemedicChains> {

    public RemedicChainsBranch(AbilityTree abilityTree, RemedicChains ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        healingSlot("chainHealing", ability.getHealValues().getChainHealing());
        intStatSlot("linkBreakRadius", ability::getLinkBreakRadius, ability::setLinkBreakRadius);
        addSlot("bonusDamage", ability.getDamageValues().getBonusDamage().value());
    }
}
