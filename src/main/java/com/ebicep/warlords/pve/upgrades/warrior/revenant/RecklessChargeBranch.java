package com.ebicep.warlords.pve.upgrades.warrior.revenant;

import com.ebicep.warlords.abilities.RecklessCharge;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class RecklessChargeBranch extends AbstractUpgradeBranch<RecklessCharge> {

    public RecklessChargeBranch(AbilityTree abilityTree, RecklessCharge ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            Value.RangedValueCritable damage = ability.getDamageValues().getChargeDamage();
            damage.min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", 1.5f);
            damage.max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", 1.5f);
            ability.setStunTimeInTicks(60);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.setAdditionalBlocks(3);
        });
    }

    @Override
    protected void registerSlots() {
        damageSlot("chargeDamage", ability.getDamageValues().getChargeDamage());
        tickDurationSlot("immobilizeDuration", UpgradeCategory.DISARM, "+{v}s Immobilize Duration", ability::getStunTimeInTicks, ability::setStunTimeInTicks);
    }
}
