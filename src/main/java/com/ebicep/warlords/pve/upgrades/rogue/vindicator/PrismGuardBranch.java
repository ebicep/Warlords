package com.ebicep.warlords.pve.upgrades.rogue.vindicator;

import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import com.ebicep.warlords.abilities.PrismGuard;
import com.ebicep.warlords.pve.upgrades.*;

public class PrismGuardBranch extends AbstractUpgradeBranch<PrismGuard> {

    public PrismGuardBranch(AbilityTree abilityTree, PrismGuard ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("bubbleBaseHealing", () -> UpgradeSlot.modifier(UpgradeCategory.HEALING, "+{v} Base Healing", ability.getHealValues().getBubbleBaseHealing().value(), FloatModifiable.ModifierType.ADDITIVE, 1));
        slot("bubbleMissingHealthHealing", () -> UpgradeSlot.modifier(UpgradeCategory.HEALING, "+{v}% Missing Health Healing", ability.getHealValues().getBubbleMissingHealthHealing().value(), FloatModifiable.ModifierType.ADDITIVE, 1));
        intStatSlot("projectileDamageReduction", ability::getProjectileDamageReduction, ability::setProjectileDamageReduction);
        intStatSlot("maxHealing", ability::getMaxHealing, ability::setMaxHealing);
        intStatSlot("bubbleRadius", ability::getBubbleRadius, ability::setBubbleRadius);
        statSlot("passiveDamageReduction", () -> (float) abilityTree.getWarlordsPlayer().getSpec().getDamageResistance(), abilityTree.getWarlordsPlayer()::setDamageResistance);
    }
}
