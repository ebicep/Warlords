package com.ebicep.warlords.pve.upgrades.warrior.revenant;

import com.ebicep.warlords.abilities.RecklessCharge;
import com.ebicep.warlords.pve.upgrades.*;

public class RecklessChargeBranch extends AbstractUpgradeBranch<RecklessCharge> {

    public RecklessChargeBranch(AbilityTree abilityTree, RecklessCharge ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("chargeDamage", ability.getDamageValues().getChargeDamage());
        tickDurationSlot("immobilizeDuration", UpgradeCategory.DISARM, "+{v}s Immobilize Duration", ability::getStunTimeInTicks, ability::setStunTimeInTicks);
        statSlot("additionalBlocks", ability::getAdditionalBlocks, ability::setAdditionalBlocks);
    }
}
