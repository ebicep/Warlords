package com.ebicep.warlords.pve.upgrades.arcanist.luminary;

import com.ebicep.warlords.abilities.SanctifiedBeacon;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.Upgrade;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class SanctifiedBeaconBranch extends AbstractUpgradeBranch<SanctifiedBeacon> {

    public SanctifiedBeaconBranch(AbilityTree abilityTree, SanctifiedBeacon ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.getHitBoxRadius().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Master Upgrade Branch", 2);
            ability.setHexIntervalTicks((int) (ability.getHexIntervalTicks() * 0.5f));
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.getHitBoxRadius().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Master Upgrade Branch", 2);
            ability.setDamageReductionPve(ability.getDamageReductionPve() + 15);
        });
    }
}
