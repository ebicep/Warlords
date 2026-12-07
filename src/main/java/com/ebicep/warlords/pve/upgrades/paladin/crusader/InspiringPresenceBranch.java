package com.ebicep.warlords.pve.upgrades.paladin.crusader;

import com.ebicep.warlords.abilities.InspiringPresence;
import com.ebicep.warlords.pve.upgrades.*;

public class InspiringPresenceBranch extends AbstractUpgradeBranch<InspiringPresence> {

    public InspiringPresenceBranch(AbilityTree abilityTree, InspiringPresence ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("energyPerSecond", UpgradeCategory.ENERGIZE, "+{v} Energy per Second", () -> UpgradeSlot.intStat(ability::getEnergyPerSecond, ability::setEnergyPerSecond));
        intStatSlot("speedBuff", ability::getSpeedBuff, ability::setSpeedBuff);
        statSlot("passiveDamageReduction", () -> (float) abilityTree.getWarlordsPlayer().getSpec().getDamageResistance(), abilityTree.getWarlordsPlayer().getSpec()::setDamageResistance);
    }
}
