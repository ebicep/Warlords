package com.ebicep.warlords.pve.upgrades.shaman.thunderlord;

import com.ebicep.warlords.abilities.LightningRod;
import com.ebicep.warlords.pve.upgrades.*;

public class LightningRodBranch extends AbstractUpgradeBranch<LightningRod> {

    public LightningRodBranch(AbilityTree abilityTree, LightningRod ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("energyRestore", null, "{v} Energy Given", () -> UpgradeSlot.intStat(ability::getEnergyRestore, ability::setEnergyRestore));
        addSlot("healthRestore", UpgradeCategory.HEALING, "{v}% Healing", ability.getHealValues().getHealthRestore().value());
    }
}
