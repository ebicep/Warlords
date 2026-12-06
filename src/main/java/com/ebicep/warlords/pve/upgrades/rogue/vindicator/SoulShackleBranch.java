package com.ebicep.warlords.pve.upgrades.rogue.vindicator;

import com.ebicep.warlords.abilities.SoulShackle;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class SoulShackleBranch extends AbstractUpgradeBranch<SoulShackle> {

    public SoulShackleBranch(AbilityTree abilityTree, SoulShackle ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("shackleDamage", ability.getDamageValues().getShackleDamage());
        tickDurationSlot("silenceDuration", null, null, ability::getSilenceDurationInTicks, ability::setSilenceDurationInTicks);
    }
}
