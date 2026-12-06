package com.ebicep.warlords.pve.upgrades.arcanist.conjurer;

import com.ebicep.warlords.abilities.AstralPlague;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class AstralPlagueBranch extends AbstractUpgradeBranch<AstralPlague> {

    public AstralPlagueBranch(AbilityTree abilityTree, AstralPlague ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setTickDuration(ability.getTickDuration() + 100);
        });
    }
}
