package com.ebicep.warlords.pve.upgrades.rogue.assassin;

import com.ebicep.warlords.abilities.ShadowStep;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class ShadowStepBranch extends AbstractUpgradeBranch<ShadowStep> {

    public ShadowStepBranch(AbilityTree abilityTree, ShadowStep ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("shadowStepDamage", ability.getDamageValues().getShadowStepDamage());
        intStatSlot("maxCharges", ability::getMaxCharges, ability::setMaxCharges);
    }
}
