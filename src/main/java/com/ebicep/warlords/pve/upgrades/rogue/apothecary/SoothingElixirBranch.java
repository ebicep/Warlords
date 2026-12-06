package com.ebicep.warlords.pve.upgrades.rogue.apothecary;

import com.ebicep.warlords.abilities.SoothingElixir;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class SoothingElixirBranch extends AbstractUpgradeBranch<SoothingElixir> {

    @Override
    public void runOnce() {
        ability.setMaxCharges(getConfigInt("runOnce.maxCharges"));
    }

    public SoothingElixirBranch(AbilityTree abilityTree, SoothingElixir ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        healingSlot("elixirHealing", ability.getHealValues().getElixirHealing());
    }
}
