package com.ebicep.warlords.pve.upgrades.arcanist.sentinel;

import com.ebicep.warlords.abilities.Sanctuary;
import com.ebicep.warlords.pve.upgrades.*;

public class SanctuaryBranch extends AbstractUpgradeBranch<Sanctuary> {

    public SanctuaryBranch(AbilityTree abilityTree, Sanctuary ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setTickDuration(ability.getTickDuration() + 100);
        });
    }

    @Override
    protected void registerSlots() {
        tickDurationSlot("hexDuration", UpgradeCategory.DURATION, "+{v}s Hex Duration", ability::getHexTickDurationIncrease, ability::setHexTickDurationIncrease);
    }
}
