package com.ebicep.warlords.pve.upgrades.mage.aquamancer;

import com.ebicep.warlords.abilities.HealingRain;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class HealingRainBranch extends AbstractUpgradeBranch<HealingRain> {

    @Override
    public void runOnce() {
        ability.getCooldown().addModifier(FloatModifiable.ModifierType.ADDITIVE, "PVE", -6);
    }

    public HealingRainBranch(AbilityTree abilityTree, HealingRain ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setTickDuration(ability.getTickDuration() + 80);
        });
    }

    @Override
    protected void registerSlots() {
        healingSlot("rainHealing", ability.getHealValues().getRainHealing());
    }
}
