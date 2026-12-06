package com.ebicep.warlords.pve.upgrades.mage.cryomancer;

import com.ebicep.warlords.abilities.FrostBolt;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class FrostboltBranch extends AbstractUpgradeBranch<FrostBolt> {

    public FrostboltBranch(AbilityTree abilityTree, FrostBolt ability) {
        super(abilityTree, ability);

        masterUpgrade2 = masterEffect(() -> {
            ability.getSplashRadius().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Master Upgrade Branch", 1.5f);
        });
    }

    @Override
    protected void registerSlots() {
        damageSlot("boltDamage", ability.getDamageValues().getBoltDamage());
        projectileSpeedSlot(ability.getProjectileSpeed());
    }
}
