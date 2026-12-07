package com.ebicep.warlords.pve.upgrades.mage.cryomancer;

import com.ebicep.warlords.abilities.FreezingBreath;
import com.ebicep.warlords.pve.upgrades.*;

public class FreezingBreathBranch extends AbstractUpgradeBranch<FreezingBreath> {

    public FreezingBreathBranch(AbilityTree abilityTree, FreezingBreath ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("freezingBreathDamage", ability.getDamageValues().getFreezingBreathDamage());
        slot("slowness", UpgradeCategory.SPEED, "+{v}% Slowness", () -> UpgradeSlot.intStat(ability::getSlowness, ability::setSlowness));
        intStatSlot("animationTime", ability::getMaxAnimationTime, ability::setMaxAnimationTime);
        intStatSlot("maxCharges", ability::getMaxCharges, ability::setMaxCharges);
    }
}
