package com.ebicep.warlords.pve.upgrades.arcanist.sentinel;

import com.ebicep.warlords.abilities.EnergySeerSentinel;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class EnergySeerBranchSentinel extends AbstractUpgradeBranch<EnergySeerSentinel> {

    public EnergySeerBranchSentinel(AbilityTree abilityTree, EnergySeerSentinel ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("seerHealingMultiplier", UpgradeCategory.HEALING, "{v}% Healing", () -> UpgradeSlot.modifier(ability.getHealValues().getSeerHealingMultiplier().value(), FloatModifiable.ModifierType.ADDITIVE, .01f));
        intStatSlot("energyPerSecondDecrease", ability::getEpsDecrease, ability::setEpsDecrease);
        intStatSlot("energyRestore", ability::getEnergyRestore, ability::setEnergyRestore);
        intStatSlot("damageResistance", ability::getDamageResistance, ability::setDamageResistance);
    }
}
