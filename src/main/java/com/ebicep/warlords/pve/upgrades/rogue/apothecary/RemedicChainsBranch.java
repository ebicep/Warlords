package com.ebicep.warlords.pve.upgrades.rogue.apothecary;

import com.ebicep.warlords.abilities.RemedicChains;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class RemedicChainsBranch extends AbstractUpgradeBranch<RemedicChains> {

    public RemedicChainsBranch(AbilityTree abilityTree, RemedicChains ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setLinkBreakRadius(ability.getLinkBreakRadius() + 20);
            ability.getDamageValues().getBonusDamage().value().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Crystallizing Chains", 80);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.setLinkBreakRadius(ability.getLinkBreakRadius() + 20);
        });
    }

    @Override
    public void runOnce() {
        ability.getDamageValues().getBonusDamage().value().addModifier(FloatModifiable.ModifierType.ADDITIVE, "PvE (Base)", 80);
    }

    @Override
    protected void registerSlots() {
        healingSlot("chainHealing", ability.getHealValues().getChainHealing());
    }
}
