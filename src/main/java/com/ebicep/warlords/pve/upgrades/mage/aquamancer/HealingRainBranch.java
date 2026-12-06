package com.ebicep.warlords.pve.upgrades.mage.aquamancer;

import com.ebicep.warlords.abilities.HealingRain;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.Upgrade;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class HealingRainBranch extends AbstractUpgradeBranch<HealingRain> {

    @Override
    public void runOnce() {
        ability.getCooldown().addModifier(FloatModifiable.ModifierType.ADDITIVE, "PVE", -6);
    }

    public HealingRainBranch(AbilityTree abilityTree, HealingRain ability) {
        super(abilityTree, ability);

        masterUpgrade = new Upgrade(
                "Electrifying Storm",
                "Healing Rain - Master Upgrade",
                """
                        +4s Duration

                        Up to 8 enemies in Healing Rain will be struck with lightning for 336 - 565 (+1% of their max health) damage every 2 seconds.""",
                50000,
                () -> {

                    ability.setTickDuration(ability.getTickDuration() + 80);
                }
        );
        masterUpgrade2 = new Upgrade(
                "Nimbus",
                "Healing Rain - Master Upgrade",
                """
                        Allies within the radius of Healing Rain are instead, granted a personal rain cloud that heals the same as the original, additionally increases EPS by 5 for the duration. The single clouds can follow allies up to 40 blocks away from you.
                        """,
                50000,
                () -> {
                }
        );
    }

    @Override
    protected void registerSlots() {
        healingSlot("rainHealing", ability.getHealValues().getRainHealing());
    }
}
