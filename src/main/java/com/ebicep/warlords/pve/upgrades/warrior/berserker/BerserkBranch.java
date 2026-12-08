package com.ebicep.warlords.pve.upgrades.warrior.berserker;

import com.ebicep.warlords.abilities.Berserk;
import com.ebicep.warlords.pve.upgrades.*;

public class BerserkBranch extends AbstractUpgradeBranch<Berserk> {

    public BerserkBranch(AbilityTree abilityTree, Berserk ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        addSlot("damageIncrease", UpgradeCategory.DAMAGE, "{v}% Damage Increase", ability.getDamageIncreasePercent());
        slot("speedBuff", UpgradeCategory.SPEED, "{v}% Speed", () -> UpgradeSlot.intStat(ability::getSpeedBuff, ability::setSpeedBuff));
    }
}
