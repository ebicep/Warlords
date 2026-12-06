package com.ebicep.warlords.pve.upgrades.mage.aquamancer;

import com.ebicep.warlords.abilities.HealingRain;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class HealingRainBranch extends AbstractUpgradeBranch<HealingRain> {

    public HealingRainBranch(AbilityTree abilityTree, HealingRain ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        healingSlot("rainHealing", ability.getHealValues().getRainHealing());
        addSlot("cooldownSeconds", ability.getCooldown());
        variable("strikeDamage", () -> ability.getDamageValues().getRainStrikeDamage());
    }
}
