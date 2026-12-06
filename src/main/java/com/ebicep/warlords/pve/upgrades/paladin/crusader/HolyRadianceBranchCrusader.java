package com.ebicep.warlords.pve.upgrades.paladin.crusader;

import com.ebicep.warlords.abilities.HolyRadianceCrusader;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class HolyRadianceBranchCrusader extends AbstractUpgradeBranch<HolyRadianceCrusader> {

    public HolyRadianceBranchCrusader(AbilityTree abilityTree, HolyRadianceCrusader ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        healingSlot("radianceHealing", getAbility().getRadianceHealing());
        intStatSlot("energyPerSecond", ability::getEnergyPerSecond, ability::setEnergyPerSecond);
        intStatSlot("markSpeed", ability::getMarkSpeed, ability::setMarkSpeed);
    }
}
