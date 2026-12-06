package com.ebicep.warlords.pve.upgrades.shaman.earthwarden;

import com.ebicep.warlords.abilities.Boulder;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.Upgrade;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class BoulderBranch extends AbstractUpgradeBranch<Boulder> {

    public BoulderBranch(AbilityTree abilityTree, Boulder ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setBoulderSpeed(ability.getBoulderSpeed() * 0.25f);
            ability.getCooldown().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Terrestrial Meteor", 2);
            Value.RangedValueCritable damage = ability.getDamageValues().getBoulderDamage();
            damage.min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", 3);
            damage.max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", 3);
            ability.getSplashRadius().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Terrestrial Meteor", 3f);
        });
        masterUpgrade2 = masterEffect(() -> {
            Value.RangedValueCritable damage = ability.getDamageValues().getBoulderDamage();
            damage.min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", 2);
            damage.max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", 2);
        });
    }

    @Override
    protected void registerSlots() {
        damageSlot("boulderDamage", ability.getDamageValues().getBoulderDamage());
    }
}
