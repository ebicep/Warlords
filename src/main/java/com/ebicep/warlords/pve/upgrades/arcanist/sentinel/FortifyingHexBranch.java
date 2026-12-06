package com.ebicep.warlords.pve.upgrades.arcanist.sentinel;

import com.ebicep.warlords.abilities.FortifyingHex;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class FortifyingHexBranch extends AbstractUpgradeBranch<FortifyingHex> {

    public FortifyingHexBranch(AbilityTree abilityTree, FortifyingHex ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setMaxEnemiesHit(200);
            ability.setMaxAlliesHit(200);
            ability.getEnergyCost().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Bolstering Hex", -10);
            ability.getDamageReduction().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Bolstering Hex", 3);
        });
    }

    @Override
    public void runOnce() {
        Value.RangedValueCritable damage = ability.getDamageValues().getHexDamage();
        damage.min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .15f);
        damage.max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .15f);
        ability.setMaxEnemiesHit(2);
        ability.setMaxAlliesHit(3);
    }

    @Override
    protected void registerSlots() {
        damageSlot("hexDamage", ability.getDamageValues().getHexDamage());
        projectileSpeedSlot(ability.getProjectileSpeed());
    }
}
