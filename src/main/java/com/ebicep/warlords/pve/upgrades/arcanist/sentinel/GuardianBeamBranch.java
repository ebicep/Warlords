package com.ebicep.warlords.pve.upgrades.arcanist.sentinel;

import com.ebicep.warlords.abilities.GuardianBeam;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

import java.util.ArrayList;

public class GuardianBeamBranch extends AbstractUpgradeBranch<GuardianBeam> {

    public GuardianBeamBranch(AbilityTree abilityTree, GuardianBeam ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            float multiplier = 1 + getConfigFloat("master.shieldHealthPercent") / 100;
            ability.getShieldValues().replaceAll(shield -> (int) (shield * multiplier));
        });
    }

    @Override
    public void runOnce() {
        super.runOnce();
        ability.setShieldValues(new ArrayList<>(getConfigFloats("pveShieldValues").stream().map(Float::intValue).toList()));
    }

    @Override
    protected void registerSlots() {
        damageSlot("beamDamage", ability.getDamageValues().getBeamDamage());
        slot("maxDistance", () -> UpgradeSlot.modifier(UpgradeCategory.HITBOX, "+{v} Block Range", ability.getMaxDistance(), FloatModifiable.ModifierType.ADDITIVE, 1));
        statSlot("runeTimerIncrease", ability::getRuneTimerIncrease, ability::setRuneTimerIncrease);
        variable("cooldownReduction", () -> ability.getRuneTimerIncrease());
    }
}
