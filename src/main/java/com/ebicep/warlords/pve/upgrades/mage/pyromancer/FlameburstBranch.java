package com.ebicep.warlords.pve.upgrades.mage.pyromancer;

import com.ebicep.warlords.abilities.FlameBurst;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class FlameburstBranch extends AbstractUpgradeBranch<FlameBurst> {

    public FlameburstBranch(AbilityTree abilityTree, FlameBurst ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setProjectileWidth(0.72D);
            ability.getProjectileSpeed().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Master Upgrade Branch", .2f);
            Value.RangedValueCritable damage = ability.getDamageValues().getFlameBurstDamage();
            damage.min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", 1f);
            damage.max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", 1f);
            ability.getSplashRadius().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Master Upgrade Branch", 5);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.getHitBoxRadius().setBaseValue(ability.getSplashRadius().getCalculatedValue()/2.5f);
            ability.getMaxDistance().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Master Upgrade Branch", -132);
            ability.getSplashRadius().setBaseValue(0);
        });
    }

    @Override
    protected void registerSlots() {
        damageSlot("flameBurstDamage", ability.getDamageValues().getFlameBurstDamage());
        slot("critMultiplier", () -> UpgradeSlot.modifier(UpgradeCategory.DAMAGE, "+{v}% Crit Multiplier", ability.getDamageValues().getFlameBurstDamage().critMultiplier(), FloatModifiable.ModifierType.ADDITIVE, 1));
    }
}
