package com.ebicep.warlords.pve.upgrades.rogue.vindicator;

import com.ebicep.warlords.abilities.RighteousStrike;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class RighteousStrikeBranch extends AbstractUpgradeBranch<RighteousStrike> {

    public RighteousStrikeBranch(AbilityTree abilityTree, RighteousStrike ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("strikeDamage", ability.getDamageValues().getStrikeDamage());
    }
}
