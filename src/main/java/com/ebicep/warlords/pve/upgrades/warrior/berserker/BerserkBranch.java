package com.ebicep.warlords.pve.upgrades.warrior.berserker;

import com.ebicep.warlords.abilities.Berserk;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class BerserkBranch extends AbstractUpgradeBranch<Berserk> {

    public BerserkBranch(AbilityTree abilityTree, Berserk ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("damageIncrease", UpgradeCategory.DAMAGE, "+{v}% Damage Increase", () -> UpgradeSlot.modifier(ability.getDamageIncreasePercent(), FloatModifiable.ModifierType.ADDITIVE, 1));
        slot("speedBuff", UpgradeCategory.SPEED, "+{v}% Speed", () -> UpgradeSlot.intStat(ability::getSpeedBuff, ability::setSpeedBuff));
    }
}
