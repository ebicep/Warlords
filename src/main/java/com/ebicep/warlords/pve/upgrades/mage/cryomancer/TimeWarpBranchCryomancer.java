package com.ebicep.warlords.pve.upgrades.mage.cryomancer;

import com.ebicep.warlords.abilities.TimeWarpCryomancer;
import com.ebicep.warlords.pve.upgrades.*;

public class TimeWarpBranchCryomancer extends AbstractUpgradeBranch<TimeWarpCryomancer> {

    public TimeWarpBranchCryomancer(AbilityTree abilityTree, TimeWarpCryomancer ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        tickDurationSlot("duration", ability::getTickDuration, ability::setTickDuration);
        slot("warpHealing", UpgradeCategory.HEALING, "+{v}% Healing", () -> UpgradeSlot.intStat(ability::getWarpHealPercentage, ability::setWarpHealPercentage));
    }
}
