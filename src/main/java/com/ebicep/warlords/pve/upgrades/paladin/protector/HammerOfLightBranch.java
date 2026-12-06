package com.ebicep.warlords.pve.upgrades.paladin.protector;

import com.ebicep.warlords.abilities.HammerOfLight;
import com.ebicep.warlords.pve.upgrades.*;

public class HammerOfLightBranch extends AbstractUpgradeBranch<HammerOfLight> {

    public HammerOfLightBranch(AbilityTree abilityTree, HammerOfLight ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("hammerDamage", ability.getDamageValues().getHammerDamage());
        healingSlot("hammerHealing", ability.getHealValues().getHammerHealing());
        addSlot("hammerRadius", ability.getHammerRadius());
        intStatSlot("crownEnergyReduction", ability::getCrownEnergyReduction, ability::setCrownEnergyReduction);
    }
}
