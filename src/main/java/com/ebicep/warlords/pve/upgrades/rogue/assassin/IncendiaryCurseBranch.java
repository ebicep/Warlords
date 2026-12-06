package com.ebicep.warlords.pve.upgrades.rogue.assassin;

import com.ebicep.warlords.abilities.IncendiaryCurse;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.Upgrade;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class IncendiaryCurseBranch extends AbstractUpgradeBranch<IncendiaryCurse> {

    public IncendiaryCurseBranch(AbilityTree abilityTree, IncendiaryCurse ability) {
        super(abilityTree, ability);

        masterUpgrade2 = masterEffect(() -> {
            ability.getHitBoxRadius().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Master Upgrade", 3);

            Value.RangedValueCritable damage = ability.getDamageValues().getCurseDamage();
            damage.min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .3f);
            damage.max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .3f);
        });
    }

    @Override
    public void runOnce() {
        Value.RangedValueCritable damage = ability.getDamageValues().getCurseDamage();
        ability.getEnergyCost().setBaseValue(40);
        ability.setBlindDurationInTicks(30);
        damage.min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .3f);
        damage.max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .3f);
    }

    @Override
    protected void registerSlots() {
        damageSlot("curseDamage", ability.getDamageValues().getCurseDamage());
    }
}
