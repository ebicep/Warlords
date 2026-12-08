package com.ebicep.warlords.pve.upgrades.mage.aquamancer;

import com.ebicep.warlords.abilities.WaterBreath;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class WaterBreathBranch extends AbstractUpgradeBranch<WaterBreath> {

    double velocity = ability.getVelocity();

    public WaterBreathBranch(AbilityTree abilityTree, WaterBreath ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        healingSlot("breathHealing", ability.getHealValues().getBreathHealing());
        slot("knockbackAndConeRange", UpgradeCategory.FORCE, "{v} Knockback\n{v} Cone range", () -> UpgradeSlot.customPercent(total -> {
            ability.setVelocity(velocity * (1 + total / 100));
            int level = Math.round(total / 15);
            ability.getHitbox().addModifier(FloatModifiable.ModifierType.ADDITIVE, UpgradeSlot.TIER_LOG, level * 2);
            ability.getMaxAnimationTime().addModifier(FloatModifiable.ModifierType.ADDITIVE, UpgradeSlot.TIER_LOG, level * 4);
        }));
        addSlot("coneRange", ability.getMaxAnimationTime());
        addSlot("coneHitbox", ability.getHitbox());
        intStatSlot("maxAnimationEffects", ability::getMaxAnimationEffects, ability::setMaxAnimationEffects);
    }
}
