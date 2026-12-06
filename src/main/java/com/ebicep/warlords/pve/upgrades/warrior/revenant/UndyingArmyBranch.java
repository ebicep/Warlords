package com.ebicep.warlords.pve.upgrades.warrior.revenant;

import com.ebicep.warlords.abilities.UndyingArmy;
import com.ebicep.warlords.pve.upgrades.*;

public class UndyingArmyBranch extends AbstractUpgradeBranch<UndyingArmy> {

    float flatHealing = ability.getFlatHealing();

    public UndyingArmyBranch(AbilityTree abilityTree, UndyingArmy ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setRadius(ability.getRadius() * 2);
            ability.setHealPeriod(10);
        });
    }

    @Override
    protected void registerSlots() {
        slot("flatHealing", () -> UpgradeSlot.stat(UpgradeCategory.HEALING, "+{v} Flat Healing", ability::getFlatHealing, ability::setFlatHealing));
    }
}
