package com.ebicep.warlords.pve.upgrades.arcanist.sentinel;

import com.ebicep.warlords.abilities.GuardianBeam;
import com.ebicep.warlords.pve.upgrades.*;

import java.util.ArrayList;

public class GuardianBeamBranch extends AbstractUpgradeBranch<GuardianBeam> {

    public GuardianBeamBranch(AbilityTree abilityTree, GuardianBeam ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            float multiplier = 1 + ability.masterValue("shieldHealthPercent") / 100;
            ability.getShieldValues().replaceAll(shield -> (int) (shield * multiplier));
        });
    }

    @Override
    public void runOnce() {
        super.runOnce();
        setConfigFloats("pveShieldValues", values -> ability.setShieldValues(new ArrayList<>(values.stream().map(Float::intValue).toList())));
    }

    @Override
    protected void registerSlots() {
        damageSlot("beamDamage", ability.getDamageValues().getBeamDamage());
        addSlot("maxDistance", UpgradeCategory.HITBOX, "{v} Block Range", ability.getMaxDistance());
        statSlot("runeTimerIncrease", ability::getRuneTimerIncrease, ability::setRuneTimerIncrease);
    }
}
