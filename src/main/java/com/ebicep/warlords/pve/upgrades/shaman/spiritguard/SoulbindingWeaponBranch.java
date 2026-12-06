package com.ebicep.warlords.pve.upgrades.shaman.spiritguard;

import com.ebicep.warlords.abilities.Soulbinding;
import com.ebicep.warlords.pve.upgrades.*;

public class SoulbindingWeaponBranch extends AbstractUpgradeBranch<Soulbinding> {

    public SoulbindingWeaponBranch(AbilityTree abilityTree, Soulbinding ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        tickDurationSlot("bindDuration", UpgradeCategory.DURATION, "+{v}s Bind Duration", ability::getBindDuration, ability::setBindDuration);
        statSlot("allyCooldownReduction", ability::getAllyCooldownReduction, ability::setAllyCooldownReduction);
        intStatSlot("maxAlliesHit", ability::getMaxAlliesHit, ability::setMaxAlliesHit);
    }
}
