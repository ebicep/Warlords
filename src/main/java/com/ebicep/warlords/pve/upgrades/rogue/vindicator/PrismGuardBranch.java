package com.ebicep.warlords.pve.upgrades.rogue.vindicator;

import com.ebicep.warlords.abilities.PrismGuard;
import com.ebicep.warlords.pve.upgrades.*;

public class PrismGuardBranch extends AbstractUpgradeBranch<PrismGuard> {

    public PrismGuardBranch(AbilityTree abilityTree, PrismGuard ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        addSlot("bubbleBaseHealing", UpgradeCategory.HEALING, "{v} Base Healing", ability.getHealValues().getBubbleBaseHealing().value());
        addSlot("bubbleMissingHealthHealing", UpgradeCategory.HEALING, "{v}% Missing Health Healing", ability.getHealValues().getBubbleMissingHealthHealing().value());
        intStatSlot("projectileDamageReduction", ability::getProjectileDamageReduction, ability::setProjectileDamageReduction);
        intStatSlot("maxHealing", ability::getMaxHealing, ability::setMaxHealing);
        intStatSlot("bubbleRadius", ability::getBubbleRadius, ability::setBubbleRadius);
        statSlot("passiveDamageReduction", () -> (float) abilityTree.getWarlordsPlayer().getSpec().getDamageResistance(), abilityTree.getWarlordsPlayer()::setDamageResistance);
    }
}
