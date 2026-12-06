package com.ebicep.warlords.pve.upgrades.shaman.spiritguard;

import com.ebicep.warlords.abilities.SpiritLink;
import com.ebicep.warlords.pve.upgrades.*;

public class SpiritLinkBranch extends AbstractUpgradeBranch<SpiritLink> {

    public SpiritLinkBranch(AbilityTree abilityTree, SpiritLink ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("bounceRange", () -> UpgradeSlot.intStat(UpgradeCategory.HITBOX, "+{v} Bounce Block Radius", ability::getBounceRange, ability::setBounceRange));
        damageSlot("linkDamage", ability.getDamageValues().getLinkDamage());
        intStatSlot("additionalBounces", ability::getAdditionalBounces, ability::setAdditionalBounces);
        statSlot("damageReductionDuration", ability::getDamageReductionDuration, ability::setDamageReductionDuration);
    }
}
