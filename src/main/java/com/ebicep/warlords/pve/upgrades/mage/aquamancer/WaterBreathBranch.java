package com.ebicep.warlords.pve.upgrades.mage.aquamancer;

import com.ebicep.warlords.abilities.WaterBreath;
import com.ebicep.warlords.pve.upgrades.*;

public class WaterBreathBranch extends AbstractUpgradeBranch<WaterBreath> {

    double velocity = ability.getVelocity();
    int coneRange = ability.getMaxAnimationTime();
    float hitbox = ability.getHitbox();

    public WaterBreathBranch(AbilityTree abilityTree, WaterBreath ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        healingSlot("breathHealing", ability.getHealValues().getBreathHealing());
        slot("force", () -> UpgradeSlot.custom(UpgradeCategory.FORCE, "+{v}% Knockback\n+{v}% Cone range", total -> {
            ability.setVelocity(velocity * (1 + total / 100));
            int level = Math.round(total / 15);
            ability.setHitbox(hitbox + level * 2);
            ability.setMaxAnimationTime(coneRange + level * 4);
        }));
        intStatSlot("coneRange", ability::getMaxAnimationTime, ability::setMaxAnimationTime);
        statSlot("coneHitbox", ability::getHitbox, ability::setHitbox);
        intStatSlot("maxAnimationEffects", ability::getMaxAnimationEffects, ability::setMaxAnimationEffects);
    }
}
