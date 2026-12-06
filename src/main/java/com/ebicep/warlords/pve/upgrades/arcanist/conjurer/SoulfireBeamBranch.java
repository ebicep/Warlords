package com.ebicep.warlords.pve.upgrades.arcanist.conjurer;

import com.ebicep.warlords.abilities.SoulfireBeam;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.Upgrade;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

import java.util.ArrayList;
import java.util.List;

public class SoulfireBeamBranch extends AbstractUpgradeBranch<SoulfireBeam> {

    @Override
    public void runOnce() {
        Value.RangedValueCritable hexDamage = ability.getDamageValues().getBeamDamage();
        hexDamage.min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .15f);
        hexDamage.max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER,"PvE", .15f);
        ability.getDamageValues().setDamageMultipliers(new ArrayList<>(List.of(1.0f, 1.25f, 1.5f, 2.0f, 3f, 4f)));
    }

    public SoulfireBeamBranch(AbilityTree abilityTree, SoulfireBeam ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.getDamageValues().getDamageMultipliers().replaceAll(aFloat -> (aFloat - 1) * 2.5f + 1);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.getHitBoxRadius().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Master Upgrade Branch", 1);
            ability.getMaxDistance().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Master Upgrade Branch", 15);
            ability.getEnergyCost().addModifier(FloatModifiable.ModifierType.ADDITIVE,"Master Upgrade Branch", -20);
            ability.setShotsFiredAtATime(3);
        });
    }

    @Override
    protected void registerSlots() {
        damageSlot("beamDamage", ability.getDamageValues().getBeamDamage());
    }
}
