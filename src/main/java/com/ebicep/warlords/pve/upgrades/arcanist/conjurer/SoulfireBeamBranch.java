package com.ebicep.warlords.pve.upgrades.arcanist.conjurer;

import com.ebicep.warlords.abilities.SoulfireBeam;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class SoulfireBeamBranch extends AbstractUpgradeBranch<SoulfireBeam> {

    public SoulfireBeamBranch(AbilityTree abilityTree, SoulfireBeam ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            float multiplier = ability.getMasterHexDamageMultiplier().getCalculatedValue();
            ability.getDamageValues().getDamageMultipliers().replaceAll(damageMultiplier -> (damageMultiplier - 1) * multiplier + 1);
        });
    }

    @Override
    public void runOnce() {
        super.runOnce();
        ability.getDamageValues().setDamageMultipliers(getConfigFloats("pveDamageMultipliers"));
    }

    @Override
    protected void registerSlots() {
        damageSlot("beamDamage", ability.getDamageValues().getBeamDamage());
        addSlot("maxDistance", ability.getMaxDistance());
        intStatSlot("shotsFired", ability::getShotsFiredAtATime, ability::setShotsFiredAtATime);
    }
}
