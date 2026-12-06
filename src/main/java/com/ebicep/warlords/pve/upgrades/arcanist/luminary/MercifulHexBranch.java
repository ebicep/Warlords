package com.ebicep.warlords.pve.upgrades.arcanist.luminary;

import com.ebicep.warlords.abilities.MercifulHex;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.Upgrade;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class MercifulHexBranch extends AbstractUpgradeBranch<MercifulHex> {

    public MercifulHexBranch(AbilityTree abilityTree, MercifulHex ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.getEnergyCost().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Master Upgrade Branch", -5);
            ability.getProjectileSpeed().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", 2);
            ability.setHexStacksPerHit(ability.getHexStacksPerHit() + 1);
            ability.setHexStacksPerHitAfter(ability.getHexStacksPerHitAfter() + 1);
            Value.RangedValueCritable healing = ability.getHealValues().getHexHealing();
            healing.min().addModifier(FloatModifiable.ModifierType.ADDITIVE, "PvE", 100f);
            healing.max().addModifier(FloatModifiable.ModifierType.ADDITIVE, "PvE", 100f);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.getEnergyCost().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Master Upgrade Branch", -15);
            ability.setTicksBetweenDot(10);
        });
    }

    @Override
    public void runOnce() {
        ability.getDamageValues()
               .getValues()
               .forEach(value -> {
                   value.forEachValue(floatModifiable -> floatModifiable.addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .15f));
               });
        ability.getHealValues()
               .getValues()
               .forEach(value -> {
                   value.forEachValue(floatModifiable -> floatModifiable.addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .15f));
               });
        ability.setMaxAlliesHit(3);
        ability.setMaxEnemiesHit(3);
    }

    @Override
    protected void registerSlots() {
        healingSlot("healValues", ability.getHealValues());
        damageSlot("hexDamage", ability.getDamageValues().getHexDamage());
    }
}
