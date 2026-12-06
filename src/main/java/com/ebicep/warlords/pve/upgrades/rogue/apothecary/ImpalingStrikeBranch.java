package com.ebicep.warlords.pve.upgrades.rogue.apothecary;

import com.ebicep.warlords.abilities.ImpalingStrike;
import com.ebicep.warlords.pve.upgrades.*;

public class ImpalingStrikeBranch extends AbstractUpgradeBranch<ImpalingStrike> {

    public ImpalingStrikeBranch(AbilityTree abilityTree, ImpalingStrike ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("strikeDamage", ability.getDamageValues().getStrikeDamage());
        slot("leechAmount", () -> UpgradeSlot.stat(UpgradeCategory.HEALING, "+{v}% Leech Heal", ability::getLeechAmount, ability::setLeechAmount));
    }
}
