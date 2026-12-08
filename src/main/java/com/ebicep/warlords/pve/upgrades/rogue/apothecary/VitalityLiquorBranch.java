package com.ebicep.warlords.pve.upgrades.rogue.apothecary;

import com.ebicep.warlords.abilities.VitalityLiquor;
import com.ebicep.warlords.pve.upgrades.*;

public class VitalityLiquorBranch extends AbstractUpgradeBranch<VitalityLiquor> {

    public VitalityLiquorBranch(AbilityTree abilityTree, VitalityLiquor ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        healingSlot("waveHealing", ability.getHealValues().getWaveHealing());
        slot("energyPerSecond", UpgradeCategory.ENERGIZE, "{v} Energy per Second", () -> UpgradeSlot.intStat(ability::getEnergyPerSecond, ability::setEnergyPerSecond));
        intStatSlot("vitalityRange", ability::getVitalityRange, ability::setVitalityRange);
        intStatSlot("energyDurationTicks", ability::getDuration, ability::setDuration);
    }
}
