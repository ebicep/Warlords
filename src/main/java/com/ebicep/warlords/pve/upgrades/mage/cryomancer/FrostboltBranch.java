package com.ebicep.warlords.pve.upgrades.mage.cryomancer;

import com.ebicep.warlords.abilities.FrostBolt;
import com.ebicep.warlords.pve.upgrades.*;

public class FrostboltBranch extends AbstractUpgradeBranch<FrostBolt> {

    public FrostboltBranch(AbilityTree abilityTree, FrostBolt ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("boltDamage", ability.getDamageValues().getBoltDamage());
        projectileSpeedSlot(ability.getProjectileSpeed());
        variable("shatterDamage", () -> ability.getDamageValues().getShatterBoltDamage());
    }
}
