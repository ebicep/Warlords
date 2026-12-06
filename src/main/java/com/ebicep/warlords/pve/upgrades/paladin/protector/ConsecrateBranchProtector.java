package com.ebicep.warlords.pve.upgrades.paladin.protector;

import com.ebicep.warlords.abilities.ConsecrateProtector;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.paladin.AbstractConsecrateBranch;

public class ConsecrateBranchProtector extends AbstractConsecrateBranch<ConsecrateProtector> {

    public ConsecrateBranchProtector(AbilityTree abilityTree, ConsecrateProtector ability) {
        super(abilityTree, ability);

        masterUpgrade2 = masterEffect(() -> {
            ability.getHitBoxRadius().setBaseValue(5);
        });
    }
}
