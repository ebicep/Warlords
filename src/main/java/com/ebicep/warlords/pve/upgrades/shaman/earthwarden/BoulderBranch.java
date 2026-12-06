package com.ebicep.warlords.pve.upgrades.shaman.earthwarden;

import com.ebicep.warlords.abilities.Boulder;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class BoulderBranch extends AbstractUpgradeBranch<Boulder> {

    public BoulderBranch(AbilityTree abilityTree, Boulder ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("boulderDamage", ability.getDamageValues().getBoulderDamage());
        statSlot("boulderSpeed", () -> (float) ability.getBoulderSpeed(), value -> ability.setBoulderSpeed(value));
        variable("earthquakeDamage", () -> ability.getDamageValues().getEarthquakeDamage());
    }
}
