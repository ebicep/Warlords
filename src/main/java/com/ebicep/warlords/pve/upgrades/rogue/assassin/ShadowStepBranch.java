package com.ebicep.warlords.pve.upgrades.rogue.assassin;

import com.ebicep.warlords.abilities.ShadowStep;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class ShadowStepBranch extends AbstractUpgradeBranch<ShadowStep> {

    public ShadowStepBranch(AbilityTree abilityTree, ShadowStep ability) {
        super(abilityTree, ability);

        masterUpgrade2 = masterEffect(() -> {
            ability.getCooldown().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Shadow Dash", 0.9f);
            ability.setMaxCharges(2);
        });
    }

    @Override
    protected void registerSlots() {
        damageSlot("shadowStepDamage", ability.getDamageValues().getShadowStepDamage());
    }
}
