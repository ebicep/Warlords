package com.ebicep.warlords.pve.upgrades.shaman.thunderlord;

import com.ebicep.warlords.abilities.CapacitorTotem;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.Upgrade;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class CapacitorTotemBranch extends AbstractUpgradeBranch<CapacitorTotem> {

    public CapacitorTotemBranch(AbilityTree abilityTree, CapacitorTotem ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            Value.RangedValueCritable damage = ability.getDamageValues().getTotemDamage();
            damage.min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Branch Upgrade", .2f);
            damage.max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Branch Upgrade", .2f);
        });
    }

    @Override
    protected void registerSlots() {
        damageSlot("totemDamage", ability.getDamageValues().getTotemDamage());
    }
}
