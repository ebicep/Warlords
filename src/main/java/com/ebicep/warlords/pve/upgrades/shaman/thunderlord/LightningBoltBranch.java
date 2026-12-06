package com.ebicep.warlords.pve.upgrades.shaman.thunderlord;

import com.ebicep.warlords.abilities.LightningBolt;
import com.ebicep.warlords.pve.upgrades.*;

public class LightningBoltBranch extends AbstractUpgradeBranch<LightningBolt> {

    public LightningBoltBranch(AbilityTree abilityTree, LightningBolt ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("boltDamage", ability.getDamageValues().getBoltDamage());
        projectileSpeedSlot(ability.getProjectileSpeed());
        intStatSlot("shotsFired", ability::getShotsFiredAtATime, ability::setShotsFiredAtATime);
        addSlot("energyCost", ability.getEnergyCost());
    }
}
