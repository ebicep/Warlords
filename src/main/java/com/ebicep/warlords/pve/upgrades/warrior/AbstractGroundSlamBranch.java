package com.ebicep.warlords.pve.upgrades.warrior;

import com.ebicep.warlords.abilities.internal.AbstractGroundSlam;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class AbstractGroundSlamBranch<T extends AbstractGroundSlam> extends AbstractUpgradeBranch<T> {

    public AbstractGroundSlamBranch(AbilityTree abilityTree, T ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("slamDamage", ability.getSlamDamage());
    }
}
