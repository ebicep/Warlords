package com.ebicep.warlords.pve.upgrades.rogue.assassin;

import com.ebicep.warlords.abilities.IncendiaryCurse;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class IncendiaryCurseBranch extends AbstractUpgradeBranch<IncendiaryCurse> {

    public IncendiaryCurseBranch(AbilityTree abilityTree, IncendiaryCurse ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("curseDamage", ability.getDamageValues().getCurseDamage());
        intStatSlot("blindDurationTicks", ability::getBlindDurationInTicks, ability::setBlindDurationInTicks);
    }
}
