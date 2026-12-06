package com.ebicep.warlords.pve.upgrades.mage.cryomancer;

import com.ebicep.warlords.abilities.TimeWarpCryomancer;
import com.ebicep.warlords.pve.upgrades.*;

public class TimeWarpBranchCryomancer extends AbstractUpgradeBranch<TimeWarpCryomancer> {

    public TimeWarpBranchCryomancer(AbilityTree abilityTree, TimeWarpCryomancer ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setTickDuration(ability.getTickDuration() * 2);
        });
    }

    @Override
    protected void registerSlots() {
        slot("warpHealing", () -> UpgradeSlot.intStat(UpgradeCategory.HEALING, "+{v}% Healing", ability::getWarpHealPercentage, ability::setWarpHealPercentage));
    }
}
