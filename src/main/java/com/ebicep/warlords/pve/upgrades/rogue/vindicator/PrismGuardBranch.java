package com.ebicep.warlords.pve.upgrades.rogue.vindicator;

import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import com.ebicep.warlords.abilities.PrismGuard;
import com.ebicep.warlords.pve.upgrades.*;

public class PrismGuardBranch extends AbstractUpgradeBranch<PrismGuard> {

    @Override
    public void runOnce() {
        ability.setTickDuration(120);
        ability.setProjectileDamageReduction(75);
        ability.setMaxHealing(ability.getMaxHealing() * 6);
    }

    public PrismGuardBranch(AbilityTree abilityTree, PrismGuard ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            abilityTree.getWarlordsPlayer().setDamageResistance(abilityTree.getWarlordsPlayer().getSpec().getDamageResistance() + 15);
            ability.setBubbleRadius(ability.getBubbleRadius() * 2);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.setBubbleRadius(ability.getBubbleRadius() * 2);
        });
    }

    @Override
    protected void registerSlots() {
        slot("bubbleBaseHealing", () -> UpgradeSlot.modifier(UpgradeCategory.HEALING, "+{v} Base Healing", ability.getHealValues().getBubbleBaseHealing().value(), FloatModifiable.ModifierType.ADDITIVE, 1));
        slot("bubbleMissingHealthHealing", () -> UpgradeSlot.modifier(UpgradeCategory.HEALING, "+{v}% Missing Health Healing", ability.getHealValues().getBubbleMissingHealthHealing().value(), FloatModifiable.ModifierType.ADDITIVE, 1));
    }
}
