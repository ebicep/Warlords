package com.ebicep.warlords.pve.upgrades.mage.pyromancer;

import com.ebicep.warlords.abilities.TimeWarpPyromancer;
import com.ebicep.warlords.pve.upgrades.*;

public class TimeWarpBranchPyromancer extends AbstractUpgradeBranch<TimeWarpPyromancer> {

    public TimeWarpBranchPyromancer(AbilityTree abilityTree, TimeWarpPyromancer ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        tickDurationSlot("duration", ability::getTickDuration, ability::setTickDuration);
        slot("warpHealing", UpgradeCategory.HEALING, "+{v}% Healing", () -> UpgradeSlot.intStat(ability::getWarpHealPercentage, ability::setWarpHealPercentage));
    }
}
