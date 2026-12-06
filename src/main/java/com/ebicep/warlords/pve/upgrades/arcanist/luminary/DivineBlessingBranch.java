package com.ebicep.warlords.pve.upgrades.arcanist.luminary;

import com.ebicep.warlords.abilities.DivineBlessing;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class DivineBlessingBranch extends AbstractUpgradeBranch<DivineBlessing> {

    public DivineBlessingBranch(AbilityTree abilityTree, DivineBlessing ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        intStatSlot("hexHealingBonus", ability::getHexHealingBonus, ability::setHexHealingBonus);
        variable("postHeal", () -> ability.getHealValues().getPostHeal());
    }
}
