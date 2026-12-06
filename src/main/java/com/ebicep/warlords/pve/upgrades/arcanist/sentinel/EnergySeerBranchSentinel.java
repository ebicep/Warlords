package com.ebicep.warlords.pve.upgrades.arcanist.sentinel;

import com.ebicep.warlords.abilities.EnergySeerSentinel;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class EnergySeerBranchSentinel extends AbstractUpgradeBranch<EnergySeerSentinel> {

    public EnergySeerBranchSentinel(AbilityTree abilityTree, EnergySeerSentinel ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setEpsDecrease(0);
            ability.setDamageResistance(ability.getDamageResistance() + 3);
            ability.setEnergyRestore(ability.getEnergyRestore() * 2);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.setEpsDecrease(0);
            ability.setTickDuration(ability.getTickDuration() + 120);
            ability.getCooldown().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Collective Vaticinator", 0.75f);
        });
    }

    @Override
    protected void registerSlots() {
        slot("seerHealingMultiplier", () -> UpgradeSlot.modifier(UpgradeCategory.HEALING, "+{v}% Healing", ability.getHealValues().getSeerHealingMultiplier().value(), FloatModifiable.ModifierType.ADDITIVE, .01f));
    }
}
