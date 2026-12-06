package com.ebicep.warlords.pve.upgrades.arcanist.sentinel;

import com.ebicep.warlords.abilities.GuardianBeam;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

import java.util.ArrayList;
import java.util.List;

public class GuardianBeamBranch extends AbstractUpgradeBranch<GuardianBeam> {

    public GuardianBeamBranch(AbilityTree abilityTree, GuardianBeam ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setRuneTimerIncrease(ability.getRuneTimerIncrease() + 3f);
            ability.getShieldValues().replaceAll(integer -> (int) (integer * 1.75f));
        });
        masterUpgrade2 = masterEffect(() -> {
            Value.RangedValueCritable damage = ability.getDamageValues().getBeamDamage();
            damage.min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .25f);
            damage.max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .25f);
        });
    }

    @Override
    public void runOnce() {
        Value.RangedValueCritable damage = ability.getDamageValues().getBeamDamage();
        damage.min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .3f);
        damage.max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .3f);
        ability.setShieldValues(new ArrayList<>(List.of(600, 1200, 2400)));
    }

    @Override
    protected void registerSlots() {
        damageSlot("beamDamage", ability.getDamageValues().getBeamDamage());
        slot("maxDistance", () -> UpgradeSlot.modifier(UpgradeCategory.HITBOX, "+{v} Block Range", ability.getMaxDistance(), FloatModifiable.ModifierType.ADDITIVE, 1));
    }
}
