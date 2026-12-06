package com.ebicep.warlords.pve.upgrades.shaman.thunderlord;

import com.ebicep.warlords.abilities.ChainLightning;
import com.ebicep.warlords.pve.upgrades.*;

public class ChainLightningBranch extends AbstractUpgradeBranch<ChainLightning> {

    public ChainLightningBranch(AbilityTree abilityTree, ChainLightning ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("chainDamage", ability.getDamageValues().getChainDamage());
        slot("range", () -> UpgradeSlot.all(
                UpgradeCategory.HITBOX,
                "+{v} Blocks Cast and Bounce Range",
                UpgradeSlot.intStat(UpgradeCategory.HITBOX, "", ability::getRadius, ability::setRadius),
                UpgradeSlot.intStat(UpgradeCategory.HITBOX, "", ability::getBounceRange, ability::setBounceRange)
        ));
        slot("additionalBounces", () -> UpgradeSlot.intStat(UpgradeCategory.LUCK, "+{v} Chain Bounce", ability::getAdditionalBounces, ability::setAdditionalBounces));
        addSlot("damageDecreasePerBounce", ability.getDamageDecreasePerBounce());
        variable("damagePerBounce", () -> Math.abs(ability.getDamageDecreasePerBounce().getCalculatedValue()));
    }
}
