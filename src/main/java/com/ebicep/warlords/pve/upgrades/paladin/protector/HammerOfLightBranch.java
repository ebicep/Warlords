package com.ebicep.warlords.pve.upgrades.paladin.protector;

import com.ebicep.warlords.abilities.HammerOfLight;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class HammerOfLightBranch extends AbstractUpgradeBranch<HammerOfLight> {

    public HammerOfLightBranch(AbilityTree abilityTree, HammerOfLight ability) {
        super(abilityTree, ability);

        masterUpgrade2 = masterEffect(() -> {
            ability.setTickDuration(ability.getTickDuration() + 160);
            ability.getHammerRadius().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Master Upgrade Branch", 5);
            ability.setCrownEnergyReduction(ability.getCrownEnergyReduction() + 15);
        });
    }

    @Override
    protected void registerSlots() {
        damageSlot("hammerDamage", ability.getDamageValues().getHammerDamage());
        healingSlot("hammerHealing", ability.getHealValues().getHammerHealing());
    }
}
