package com.ebicep.warlords.pve.upgrades.shaman.spiritguard;

import com.ebicep.warlords.abilities.Repentance;
import com.ebicep.warlords.pve.upgrades.*;

public class RepentanceBranch extends AbstractUpgradeBranch<Repentance> {

    public RepentanceBranch(AbilityTree abilityTree, Repentance ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("damageConversion", () -> UpgradeSlot.stat(UpgradeCategory.DAMAGE, "+{v}% Damage Conversion", ability::getDamageConvertPercent, ability::setDamageConvertPercent));
        intStatSlot("poolDecay", ability::getPoolDecay, ability::setPoolDecay);
        statSlot("energyConvertPercent", ability::getEnergyConvertPercent, ability::setEnergyConvertPercent);
    }
}
