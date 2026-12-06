package com.ebicep.warlords.pve.upgrades.warrior.berserker;

import com.ebicep.warlords.abilities.Berserk;
import com.ebicep.warlords.pve.upgrades.*;

public class BerserkBranch extends AbstractUpgradeBranch<Berserk> {

    int speedBuff = ability.getSpeedBuff();

    public BerserkBranch(AbilityTree abilityTree, Berserk ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setDamageIncreasePercent(ability.getDamageIncreasePercent() + 20);
        });
    }

    @Override
    protected void registerSlots() {
        slot("damageIncrease", () -> UpgradeSlot.stat(UpgradeCategory.DAMAGE, "+{v}% Damage Increase", ability::getDamageIncreasePercent, ability::setDamageIncreasePercent));
        slot("speedBuff", () -> UpgradeSlot.intStat(UpgradeCategory.SPEED, "+{v}% Speed", ability::getSpeedBuff, ability::setSpeedBuff));
    }
}
