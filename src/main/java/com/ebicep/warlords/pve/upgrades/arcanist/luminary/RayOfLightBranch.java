package com.ebicep.warlords.pve.upgrades.arcanist.luminary;

import com.ebicep.warlords.abilities.RayOfLight;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.UpgradeSlot;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class RayOfLightBranch extends AbstractUpgradeBranch<RayOfLight> {

    public RayOfLightBranch(AbilityTree abilityTree, RayOfLight ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        healingSlot("rayHealing", ability.getHealValues().getRayHealing());
        slot("cooldownIncrease", () -> UpgradeSlot.modifier(null, null, ability.getCooldown(), FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, .01f));
    }
}
