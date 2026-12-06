package com.ebicep.warlords.pve.upgrades.rogue.vindicator;

import com.ebicep.warlords.abilities.HeartToHeart;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.Upgrade;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class HeartToHeartBranch extends AbstractUpgradeBranch<HeartToHeart> {

    public HeartToHeartBranch(AbilityTree abilityTree, HeartToHeart ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setTargetEnemies(true);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.getHitBoxRadius().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Master Upgrade Branch", 10);
        });
    }
}
