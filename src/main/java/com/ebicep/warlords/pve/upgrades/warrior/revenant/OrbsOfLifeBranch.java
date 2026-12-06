package com.ebicep.warlords.pve.upgrades.warrior.revenant;

import com.ebicep.warlords.abilities.OrbsOfLife;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class OrbsOfLifeBranch extends AbstractUpgradeBranch<OrbsOfLife> {

    public OrbsOfLifeBranch(AbilityTree abilityTree, OrbsOfLife ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.getHealValues().getOrbHealing().value().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Orbs of Time", .3f);
            ability.setOrbTickDuration(ability.getOrbTickDuration() * 2);
            ability.setHealingIncrease(ability.getHealingIncrease() * 2);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.getHealValues().getOrbHealing().value().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Orbs of Eruption", 0.5f);
        });
    }

    @Override
    protected void registerSlots() {
        healingSlot("orbHealing", ability.getHealValues().getOrbHealing());
    }
}
