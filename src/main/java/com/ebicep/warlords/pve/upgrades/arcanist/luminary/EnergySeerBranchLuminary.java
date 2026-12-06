package com.ebicep.warlords.pve.upgrades.arcanist.luminary;

import com.ebicep.warlords.abilities.EnergySeerLuminary;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class EnergySeerBranchLuminary extends AbstractUpgradeBranch<EnergySeerLuminary> {

    public EnergySeerBranchLuminary(AbilityTree abilityTree, EnergySeerLuminary ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setEpsDecrease(0);
            ability.setHealingIncrease(ability.getHealingIncrease() + 20);
            ability.setEnergyRestore(ability.getEnergyRestore() * 3);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.setEpsDecrease(0);
            ability.setTickDuration(ability.getTickDuration() + 100);
            ability.getCooldown().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Benevolent Gaze", 0.8f);
        });
    }
}
