package com.ebicep.warlords.pve.upgrades.arcanist.sentinel;

import com.ebicep.warlords.abilities.MysticalBarrier;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class MysticalBarrierBranch extends AbstractUpgradeBranch<MysticalBarrier> {

    public MysticalBarrierBranch(AbilityTree abilityTree, MysticalBarrier ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.getCooldown().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Transcendent Barrier", 0.8f);
            ability.setShieldMaxHealth(ability.getShieldMaxHealth() + 3000);
            ability.setShieldIncrease(ability.getShieldIncrease() + 80);
            ability.setTickDuration(ability.getTickDuration() + 60);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.setGuardianBeamShieldMultiplier(3);
        });
    }
}
