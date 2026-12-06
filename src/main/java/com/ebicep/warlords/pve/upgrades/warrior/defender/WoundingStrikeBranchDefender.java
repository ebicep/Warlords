package com.ebicep.warlords.pve.upgrades.warrior.defender;

import com.ebicep.warlords.abilities.WoundingStrikeDefender;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class WoundingStrikeBranchDefender extends AbstractUpgradeBranch<WoundingStrikeDefender> {

    public WoundingStrikeBranchDefender(AbilityTree abilityTree, WoundingStrikeDefender ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("strikeDamage", ability.getDamageValues().getStrikeDamage());
        addSlot("strikeCritChance", ability.getDamageValues().getStrikeDamage().critChance());
        addSlot("strikeCritMultiplier", ability.getDamageValues().getStrikeDamage().critMultiplier());
        addSlot("maxHealth", abilityTree.getWarlordsPlayer().getHealth());
    }
}
