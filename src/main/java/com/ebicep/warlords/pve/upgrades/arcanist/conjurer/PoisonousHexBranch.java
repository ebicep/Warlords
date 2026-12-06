package com.ebicep.warlords.pve.upgrades.arcanist.conjurer;

import com.ebicep.warlords.abilities.PoisonousHex;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class PoisonousHexBranch extends AbstractUpgradeBranch<PoisonousHex> {

    public PoisonousHexBranch(AbilityTree abilityTree, PoisonousHex ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setTicksBetweenDot(10);
            ability.setMaxEnemiesHit(ability.getMaxEnemiesHit() + 28);
        });
        masterUpgrade2 = masterEffect(() -> {
            Value.RangedValueCritable damage = ability.getDamageValues().getHexDamage();
            damage.min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", .45f);
            damage.max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", .45f);
            ability.setMaxEnemiesHit(ability.getMaxEnemiesHit() + 12);
            ability.setMaxStacks(5);
        });
    }

    @Override
    public void runOnce() {
        Value.RangedValueCritable hexDamage = ability.getDamageValues().getHexDamage();
        hexDamage.min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .2f);
        hexDamage.max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .2f);
        ability.setMaxEnemiesHit(4);
    }

    @Override
    protected void registerSlots() {
        damageSlot("hexDamage", ability.getDamageValues().getHexDamage());
        projectileSpeedSlot(ability.getProjectileSpeed());
    }
}
