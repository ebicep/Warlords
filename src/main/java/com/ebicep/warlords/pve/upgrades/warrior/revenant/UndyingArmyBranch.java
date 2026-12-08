package com.ebicep.warlords.pve.upgrades.warrior.revenant;

import com.ebicep.warlords.abilities.UndyingArmy;
import com.ebicep.warlords.pve.upgrades.*;

public class UndyingArmyBranch extends AbstractUpgradeBranch<UndyingArmy> {

    public UndyingArmyBranch(AbilityTree abilityTree, UndyingArmy ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("flatHealing", UpgradeCategory.HEALING, "{v} Flat Healing", () -> UpgradeSlot.stat(ability::getFlatHealing, ability::setFlatHealing));
        intStatSlot("radius", ability::getRadius, ability::setRadius);
        intStatSlot("healIntervalTicks", ability::getHealPeriod, ability::setHealPeriod);
    }
}
