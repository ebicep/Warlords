package com.ebicep.warlords.pve.upgrades.shaman.thunderlord;

import com.ebicep.warlords.abilities.LightningBolt;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class LightningBoltBranch extends AbstractUpgradeBranch<LightningBolt> {

    public LightningBoltBranch(AbilityTree abilityTree, LightningBolt ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.getEnergyCost().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Master Upgrade Branch", -10);
            ability.setShotsFiredAtATime(3);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.getEnergyCost().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Master Upgrade Branch", 10);
        });
    }

    @Override
    protected void registerSlots() {
        damageSlot("boltDamage", ability.getDamageValues().getBoltDamage());
        projectileSpeedSlot(ability.getProjectileSpeed());
    }
}
