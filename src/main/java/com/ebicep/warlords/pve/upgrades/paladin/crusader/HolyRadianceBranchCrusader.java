package com.ebicep.warlords.pve.upgrades.paladin.crusader;

import com.ebicep.warlords.abilities.HolyRadianceCrusader;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class HolyRadianceBranchCrusader extends AbstractUpgradeBranch<HolyRadianceCrusader> {

    public HolyRadianceBranchCrusader(AbilityTree abilityTree, HolyRadianceCrusader ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setEnergyPerSecond(ability.getEnergyPerSecond() * 3);
            ability.setMarkSpeed(ability.getMarkSpeed() * 3);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.setEnergyPerSecond(ability.getEnergyPerSecond() + 10);
        });
    }

    @Override
    protected void registerSlots() {
        healingSlot("radianceHealing", getAbility().getRadianceHealing());
    }
}
