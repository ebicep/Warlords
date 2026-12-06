package com.ebicep.warlords.pve.upgrades.rogue.apothecary;

import com.ebicep.warlords.abilities.VitalityLiquor;
import com.ebicep.warlords.pve.upgrades.*;

public class VitalityLiquorBranch extends AbstractUpgradeBranch<VitalityLiquor> {

    int energyPerSecond = ability.getEnergyPerSecond();
    int vitalityRange = ability.getVitalityRange();

    public VitalityLiquorBranch(AbilityTree abilityTree, VitalityLiquor ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setVitalityRange(vitalityRange * 2);
            ability.setDuration(ability.getDuration() * 2);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.setDuration(ability.getDuration() * 2);
        });
    }

    @Override
    protected void registerSlots() {
        healingSlot("waveHealing", ability.getHealValues().getWaveHealing());
        slot("energyPerSecond", () -> UpgradeSlot.intStat(UpgradeCategory.ENERGIZE, "+{v} Energy per Second", ability::getEnergyPerSecond, ability::setEnergyPerSecond));
    }
}
