package com.ebicep.warlords.pve.upgrades.mage.cryomancer;

import com.ebicep.warlords.abilities.FreezingBreath;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class FreezingBreathBranch extends AbstractUpgradeBranch<FreezingBreath> {

    int slowness = ability.getSlowness();

    public FreezingBreathBranch(AbilityTree abilityTree, FreezingBreath ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            Value.RangedValueCritable damage = ability.getDamageValues().getFreezingBreathDamage();
            damage.min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", .5f);
            damage.max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", .5f);
            ability.getHitBoxRadius().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Master Upgrade Branch", 1.6f);
            ability.setMaxAnimationTime(ability.getMaxAnimationTime() * 2);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.getHitBoxRadius().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Master Upgrade Branch", 1.6f);
            ability.setMaxAnimationTime(ability.getMaxAnimationTime() * 2);
            ability.setMaxCharges(ability.getMaxCharges() + 1);
        });
    }

    @Override
    protected void registerSlots() {
        damageSlot("freezingBreathDamage", ability.getDamageValues().getFreezingBreathDamage());
        slot("slowness", () -> UpgradeSlot.intStat(UpgradeCategory.SPEED, "+{v}% Slowness", ability::getSlowness, ability::setSlowness));
    }
}
