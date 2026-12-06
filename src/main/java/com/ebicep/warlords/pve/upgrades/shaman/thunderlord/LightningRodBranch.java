package com.ebicep.warlords.pve.upgrades.shaman.thunderlord;

import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import com.ebicep.warlords.abilities.LightningRod;
import com.ebicep.warlords.pve.upgrades.*;

public class LightningRodBranch extends AbstractUpgradeBranch<LightningRod> {

    int energyRestore = ability.getEnergyRestore();

    public LightningRodBranch(AbilityTree abilityTree, LightningRod ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("energyRestore", () -> UpgradeSlot.intStat(null, "+{v} Energy Given", ability::getEnergyRestore, ability::setEnergyRestore));
        slot("healthRestore", () -> UpgradeSlot.modifier(UpgradeCategory.HEALING, "+{v}% Healing", ability.getHealValues().getHealthRestore().value(), FloatModifiable.ModifierType.ADDITIVE, 1));
    }
}
