package com.ebicep.warlords.pve.upgrades.rogue.apothecary;

import com.ebicep.warlords.abilities.SoothingElixir;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class SoothingElixirBranch extends AbstractUpgradeBranch<SoothingElixir> {

    public SoothingElixirBranch(AbilityTree abilityTree, SoothingElixir ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        healingSlot("elixirHealing", ability.getHealValues().getElixirHealing());
        intStatSlot("maxCharges", ability::getMaxCharges, ability::setMaxCharges);
    }
}
