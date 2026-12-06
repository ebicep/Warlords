package com.ebicep.warlords.pve.upgrades.paladin.crusader;

import com.ebicep.warlords.abilities.ConsecrateCrusader;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.paladin.AbstractConsecrateBranch;

public class ConsecrateBranchCrusader extends AbstractConsecrateBranch<ConsecrateCrusader> {

    public ConsecrateBranchCrusader(AbilityTree abilityTree, ConsecrateCrusader ability) {
        super(abilityTree, ability);

        masterUpgrade2 = masterEffect(() -> {
            ability.getHitBoxRadius().setBaseValue(5);
        });
    }
}
