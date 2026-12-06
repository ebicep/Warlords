package com.ebicep.warlords.pve.upgrades.mage.aquamancer;

import com.ebicep.warlords.abilities.TimeWarpAquamancer;
import com.ebicep.warlords.pve.upgrades.*;

public class TimeWarpBranchAquamancer extends AbstractUpgradeBranch<TimeWarpAquamancer> {

    public TimeWarpBranchAquamancer(AbilityTree abilityTree, TimeWarpAquamancer ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        tickDurationSlot("duration", null, null, ability::getTickDuration, ability::setTickDuration);
        slot("warpHealing", () -> UpgradeSlot.intStat(UpgradeCategory.HEALING, "+{v}% Healing", ability::getWarpHealPercentage, ability::setWarpHealPercentage));
    }
}
