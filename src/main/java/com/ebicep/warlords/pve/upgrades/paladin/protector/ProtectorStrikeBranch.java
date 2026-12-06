package com.ebicep.warlords.pve.upgrades.paladin.protector;

import com.ebicep.warlords.abilities.ProtectorsStrike;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.Upgrade;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class ProtectorStrikeBranch extends AbstractUpgradeBranch<ProtectorsStrike> {

    public ProtectorStrikeBranch(AbilityTree abilityTree, ProtectorsStrike ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setStrikeRadius(ability.getStrikeRadius() * 2);
            ability.setMaxAllies(ability.getMaxAllies() + 2);
        });
        masterUpgrade2 = masterEffect(() -> {
            Value.RangedValueCritable damage = ability.getDamageValues().getStrikeDamage();
            damage.min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", .2f);
            damage.max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", .2f);
            ability.getDamageValues().getStrikeDamage().critChance().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Master Upgrade Branch", 15);
            ability.setStrikeRadius(ability.getStrikeRadius() * 2);
            ability.setMaxAllies(ability.getMaxAllies() + 1);
        });
    }

    @Override
    public void runOnce() {
        Value.RangedValueCritable damage = ability.getDamageValues().getStrikeDamage();
        damage.min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .3f);
        damage.max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .3f);
    }

    @Override
    protected void registerSlots() {
        damageSlot("strikeDamage", ability.getDamageValues().getStrikeDamage());
    }
}
