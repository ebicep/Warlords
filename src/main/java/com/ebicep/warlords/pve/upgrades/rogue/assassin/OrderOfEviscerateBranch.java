package com.ebicep.warlords.pve.upgrades.rogue.assassin;

import com.ebicep.warlords.abilities.OrderOfEviscerate;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class OrderOfEviscerateBranch extends AbstractUpgradeBranch<OrderOfEviscerate> {

    public OrderOfEviscerateBranch(AbilityTree abilityTree, OrderOfEviscerate ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        statSlot("vulnerableDamageBonus", ability::getVulnerableDamageBonus, ability::setVulnerableDamageBonus);
    }
}
