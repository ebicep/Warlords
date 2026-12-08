package com.ebicep.warlords.pve.upgrades.mage.aquamancer;

import com.ebicep.warlords.abilities.WaterBreath;
import com.ebicep.warlords.pve.upgrades.*;

public class WaterBreathBranch extends AbstractUpgradeBranch<WaterBreath> {

    public WaterBreathBranch(AbilityTree abilityTree, WaterBreath ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        healingSlot("breathHealing", ability.getHealValues().getBreathHealing());
        slot("knockback", UpgradeCategory.FORCE, "{v} Knockback", () -> UpgradeSlot.stat(() -> (float) ability.getVelocity(), ability::setVelocity));
        addSlot("coneRange", null, "{v} Block Cone Range", ability.getHitbox());
        // particles only
        addSlot("coneAnimationTicks", ability.getMaxAnimationTime());
        intStatSlot("maxAnimationEffects", ability::getMaxAnimationEffects, ability::setMaxAnimationEffects);
    }
}
