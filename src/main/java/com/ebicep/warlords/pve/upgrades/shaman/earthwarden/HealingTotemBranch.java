package com.ebicep.warlords.pve.upgrades.shaman.earthwarden;

import com.ebicep.warlords.abilities.HealingTotem;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class HealingTotemBranch extends AbstractUpgradeBranch<HealingTotem> {

    public HealingTotemBranch(AbilityTree abilityTree, HealingTotem ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        healingSlot("totemHealing", ability.getHealValues().getTotemHealing());
        statSlot("healingIncrement", ability::getHealingIncrement, ability::setHealingIncrement);
    }
}
