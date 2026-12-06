package com.ebicep.warlords.pve.upgrades.mage.aquamancer;

import com.ebicep.warlords.abilities.TimeWarpAquamancer;
import com.ebicep.warlords.pve.upgrades.*;

public class TimeWarpBranchAquamancer extends AbstractUpgradeBranch<TimeWarpAquamancer> {

    public TimeWarpBranchAquamancer(AbilityTree abilityTree, TimeWarpAquamancer ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setTickDuration(ability.getTickDuration() * 3);
        });
    }

    @Override
    protected void registerSlots() {
        slot("warpHealing", () -> UpgradeSlot.intStat(UpgradeCategory.HEALING, "+{v}% Healing", ability::getWarpHealPercentage, ability::setWarpHealPercentage));
    }
}
