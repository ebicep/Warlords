package com.ebicep.warlords.pve.upgrades.rogue.apothecary;

import com.ebicep.warlords.abilities.SoothingElixir;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.Upgrade;

public class SoothingElixirBranch extends AbstractUpgradeBranch<SoothingElixir> {

    @Override
    public void runOnce() {
        ability.setMaxCharges(getConfigInt("runOnce.maxCharges"));
    }

    public SoothingElixirBranch(AbilityTree abilityTree, SoothingElixir ability) {
        super(abilityTree, ability);

        masterUpgrade = new Upgrade(
                "Alleviating Elixir",
                "Soothing Elixir - Master Upgrade",
                "Soothing Puddle now heals every 0.25s instead of 1s within the puddle radius and inflicts LEECH with 2 extra stacks.",
                50000,
                () -> {

                }
        );
        masterUpgrade2 = new Upgrade(
                "Healing Elixir",
                "Soothing Elixir - Master Upgrade",
                """
                        Allies hit by Soothing Elixir, including the caster, have all current debuffs removed and become immune to debuffs for 5s. Additionally, for every target hit, increase the users max HP by 1.5% (max 25%) for 5s.
                        """,
                50000,
                () -> {

                }
        );
    }

    @Override
    protected void registerSlots() {
        healingSlot("elixirHealing", ability.getHealValues().getElixirHealing());
    }
}
