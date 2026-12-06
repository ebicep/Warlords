package com.ebicep.warlords.pve.upgrades.arcanist.luminary;

import com.ebicep.warlords.abilities.DivineBlessing;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class DivineBlessingBranch extends AbstractUpgradeBranch<DivineBlessing> {

    public DivineBlessingBranch(AbilityTree abilityTree, DivineBlessing ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setTickDuration(ability.getTickDuration() + 100);
            ability.setHexHealingBonus(ability.getHexHealingBonus() + 10);
        });
    }
}
