package com.ebicep.warlords.pve.upgrades.paladin.protector;

import com.ebicep.warlords.abilities.HolyRadianceProtector;
import com.ebicep.warlords.pve.upgrades.*;

public class HolyRadianceBranchProtector extends AbstractUpgradeBranch<HolyRadianceProtector> {

    public HolyRadianceBranchProtector(AbilityTree abilityTree, HolyRadianceProtector ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        healingSlot("radianceHealing", ability.getRadianceHealing());
        slot("markHealing", UpgradeCategory.DAMAGE, "+{v}% Mark Healing Bonus", () -> UpgradeSlot.stat(ability::getMarkBonusHealing, ability::setMarkBonusHealing));
        statSlot("markDuration", ability::getMarkDuration, ability::setMarkDuration);
        addSlot("markRadius", ability.getMarkRadius());
    }
}
