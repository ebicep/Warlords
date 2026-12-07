package com.ebicep.warlords.pve.upgrades.mage.pyromancer;

import com.ebicep.warlords.abilities.FlameBurst;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class FlameburstBranch extends AbstractUpgradeBranch<FlameBurst> {

    public FlameburstBranch(AbilityTree abilityTree, FlameBurst ability) {
        super(abilityTree, ability);

        masterUpgrade2 = masterEffect(() -> {
            ability.getHitBoxRadius().setBaseValue(ability.getSplashRadius().getCalculatedValue() / ability.getMaster2SplashToHitboxDivisor().getCalculatedValue());
            ability.getSplashRadius().setBaseValue(0);
        });
    }

    @Override
    protected void registerSlots() {
        damageSlot("flameBurstDamage", ability.getDamageValues().getFlameBurstDamage());
        slot("critMultiplier", () -> UpgradeSlot.modifier(UpgradeCategory.DAMAGE, "+{v}% Crit Multiplier", ability.getDamageValues().getFlameBurstDamage().critMultiplier(), FloatModifiable.ModifierType.ADDITIVE, 1));
        projectileSpeedSlot(ability.getProjectileSpeed());
        addSlot("maxDistance", ability.getMaxDistance());
        statSlot("projectileWidth", () -> (float) ability.getProjectileWidth(), value -> ability.setProjectileWidth(value));
    }
}
