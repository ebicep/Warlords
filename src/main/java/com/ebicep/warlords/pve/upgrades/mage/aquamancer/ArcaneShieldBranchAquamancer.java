package com.ebicep.warlords.pve.upgrades.mage.aquamancer;

import com.ebicep.warlords.abilities.ArcaneShieldAquamancer;
import com.ebicep.warlords.abilities.ArcaneShieldCryomancer;
import com.ebicep.warlords.pve.upgrades.*;

public class ArcaneShieldBranchAquamancer extends AbstractUpgradeBranch<ArcaneShieldAquamancer> {

    public ArcaneShieldBranchAquamancer(AbilityTree abilityTree, ArcaneShieldAquamancer ability) {
        super(abilityTree, ability);

        masterUpgrade = new Upgrade(
                "Arcane Aegis",
                "Arcane Shield - Master Upgrade",
                "When arcane shield ends or breaks, unleash a shockwave that stuns enemies for 6 seconds within a 6 block radius.",
                50000,
                () -> {

                }
        );
        masterUpgrade2 = new Upgrade(
                "Arcane Energy",
                "Arcane Shield - Master Upgrade",
                """
                        When arcane shield ends or breaks, gain the ARC status for 6s reducing the energy cost of Right-Click attacks by 25%.
                        """,
                50000,
                () -> {

                }
        );
    }

    @Override
    protected void registerSlots() {
        slot("shieldPercentage", () -> UpgradeSlot.stat(
                UpgradeCategory.SHIELD,
                "+{v}% Shield Health",
                ability::getShieldPercentage,
                value -> {
                    ability.setShieldPercentage(value);
                    ability.updateCustomStats(abilityTree.getWarlordsPlayer());
                }
        ));
    }
}
