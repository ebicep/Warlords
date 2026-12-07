package com.ebicep.warlords.pve.upgrades.mage.aquamancer;

import com.ebicep.warlords.abilities.TimeWarpAquamancer;
import com.ebicep.warlords.pve.upgrades.*;

public class TimeWarpBranchAquamancer extends AbstractUpgradeBranch<TimeWarpAquamancer> {

    public TimeWarpBranchAquamancer(AbilityTree abilityTree, TimeWarpAquamancer ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        tickDurationSlot("duration", ability::getTickDuration, ability::setTickDuration);
        slot("warpHealing", UpgradeCategory.HEALING, "+{v}% Healing", () -> UpgradeSlot.intStat(ability::getWarpHealPercentage, ability::setWarpHealPercentage));
    }
}
