package com.ebicep.warlords.pve.upgrades.rogue.assassin;

import com.ebicep.warlords.abilities.MirrorBlossom;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class MirrorBlossomBranch extends AbstractUpgradeBranch<MirrorBlossom> {

    public MirrorBlossomBranch(AbilityTree abilityTree, MirrorBlossom ability) {
        super(abilityTree, ability);

        master2Effect = () -> {
            abilityTree.getWarlordsPlayer().getSpeed().addBaseModifier(ability.master2Value("speedPercent"));
        };
    }
}
