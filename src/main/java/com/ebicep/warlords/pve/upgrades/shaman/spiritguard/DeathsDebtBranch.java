package com.ebicep.warlords.pve.upgrades.shaman.spiritguard;

import com.ebicep.warlords.abilities.DeathsDebt;
import com.ebicep.warlords.pve.upgrades.*;

public class DeathsDebtBranch extends AbstractUpgradeBranch<DeathsDebt> {

    public DeathsDebtBranch(AbilityTree abilityTree, DeathsDebt ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("radius", UpgradeCategory.HITBOX, "+{v} Block Radius", () -> UpgradeSlot.all(
                UpgradeSlot.intStat(ability::getDebtRadius, ability::setDebtRadius),
                UpgradeSlot.intStat(ability::getRespiteRadius, ability::setRespiteRadius)
        ));
        statSlot("delayedDamageTaken", ability::getDelayedDamageTaken, ability::setDelayedDamageTaken);
        statSlot("damagePercent", ability::getDamagePercent, ability::setDamagePercent);
    }
}
