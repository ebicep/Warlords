package com.ebicep.warlords.pve.upgrades.mage.pyromancer;

import com.ebicep.warlords.abilities.TimeWarpPyromancer;
import com.ebicep.warlords.pve.upgrades.*;

public class TimeWarpBranchPyromancer extends AbstractUpgradeBranch<TimeWarpPyromancer> {

    public TimeWarpBranchPyromancer(AbilityTree abilityTree, TimeWarpPyromancer ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        tickDurationSlot("duration", null, null, ability::getTickDuration, ability::setTickDuration);
        slot("warpHealing", () -> UpgradeSlot.intStat(UpgradeCategory.HEALING, "+{v}% Healing", ability::getWarpHealPercentage, ability::setWarpHealPercentage));
    }
}
