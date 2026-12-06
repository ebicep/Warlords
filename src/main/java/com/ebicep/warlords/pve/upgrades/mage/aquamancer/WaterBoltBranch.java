package com.ebicep.warlords.pve.upgrades.mage.aquamancer;

import com.ebicep.warlords.abilities.WaterBolt;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.Upgrade;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class WaterBoltBranch extends AbstractUpgradeBranch<WaterBolt> {

    public WaterBoltBranch(AbilityTree abilityTree, WaterBolt ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.getProjectileSpeed().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", 1);
            abilityTree.getWarlordsPlayer().getEnergyPerHit().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Master Upgrade Branch", 6);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.getProjectileSpeed().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", 1);
            ability.getHealValues().getBoltHealing().critMultiplier().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Master Upgrade Branch", 25);
        });
    }

    @Override
    protected void registerSlots() {
        healingSlot("boltHealing", ability.getHealValues().getBoltHealing());
        damageSlot("boltDamage", ability.getDamageValues().getBoltDamage());
    }
}
