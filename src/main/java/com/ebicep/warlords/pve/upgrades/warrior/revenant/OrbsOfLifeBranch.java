package com.ebicep.warlords.pve.upgrades.warrior.revenant;

import com.ebicep.warlords.abilities.OrbsOfLife;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class OrbsOfLifeBranch extends AbstractUpgradeBranch<OrbsOfLife> {

    public OrbsOfLifeBranch(AbilityTree abilityTree, OrbsOfLife ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        healingSlot("orbHealing", ability.getHealValues().getOrbHealing());
        intStatSlot("orbDurationTicks", ability::getOrbTickDuration, ability::setOrbTickDuration);
        intStatSlot("healingIncrease", ability::getHealingIncrease, ability::setHealingIncrease);
    }
}
