package com.ebicep.warlords.pve.upgrades.mage.aquamancer;

import com.ebicep.warlords.abilities.WaterBolt;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class WaterBoltBranch extends AbstractUpgradeBranch<WaterBolt> {

    public WaterBoltBranch(AbilityTree abilityTree, WaterBolt ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        healingSlot("boltHealing", ability.getHealValues().getBoltHealing());
        damageSlot("boltDamage", ability.getDamageValues().getBoltDamage());
        projectileSpeedSlot(ability.getProjectileSpeed());
        addSlot("energyPerHit", abilityTree.getWarlordsPlayer().getEnergyPerHit());
        addSlot("healingCritMultiplier", ability.getHealValues().getBoltHealing().critMultiplier());
    }
}
