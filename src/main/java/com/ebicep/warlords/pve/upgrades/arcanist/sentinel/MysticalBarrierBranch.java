package com.ebicep.warlords.pve.upgrades.arcanist.sentinel;

import com.ebicep.warlords.abilities.MysticalBarrier;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class MysticalBarrierBranch extends AbstractUpgradeBranch<MysticalBarrier> {

    public MysticalBarrierBranch(AbilityTree abilityTree, MysticalBarrier ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        intStatSlot("shieldMaxHealth", ability::getShieldMaxHealth, ability::setShieldMaxHealth);
        intStatSlot("shieldIncrease", ability::getShieldIncrease, ability::setShieldIncrease);
        statSlot("guardianBeamShieldMultiplier", ability::getGuardianBeamShieldMultiplier, ability::setGuardianBeamShieldMultiplier);
    }
}
