package com.ebicep.warlords.pve.upgrades.mage.pyromancer;

import com.ebicep.warlords.abilities.Inferno;
import com.ebicep.warlords.pve.upgrades.*;

public class InfernoBranch extends AbstractUpgradeBranch<Inferno> {

    public InfernoBranch(AbilityTree abilityTree, Inferno ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setTickDuration(ability.getTickDuration() + 100);
        });
    }

    @Override
    protected void registerSlots() {
        slot("critMultiplier", () -> UpgradeSlot.intStat(UpgradeCategory.DAMAGE, "+{v}% Crit Multiplier", ability::getCritMultiplierIncrease, ability::setCritMultiplierIncrease));
    }
}
