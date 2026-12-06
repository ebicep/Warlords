package com.ebicep.warlords.pve.upgrades.arcanist.luminary;

import com.ebicep.warlords.abilities.MercifulHex;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.UpgradeSlot;

public class MercifulHexBranch extends AbstractUpgradeBranch<MercifulHex> {

    public MercifulHexBranch(AbilityTree abilityTree, MercifulHex ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        healingSlot("healValues", ability.getHealValues());
        damageSlot("hexDamage", ability.getDamageValues().getHexDamage());
        damageSlot("allDamage", ability.getDamageValues());
        addSlot("hexHealingFlat", ability.getHealValues().getHexHealing().min(), ability.getHealValues().getHexHealing().max());
        projectileSpeedSlot(ability.getProjectileSpeed());
        slot("hexStacks", () -> UpgradeSlot.all(
                null,
                null,
                UpgradeSlot.intStat(null, null, ability::getHexStacksPerHit, ability::setHexStacksPerHit),
                UpgradeSlot.intStat(null, null, ability::getHexStacksPerHitAfter, ability::setHexStacksPerHitAfter)
        ));
        intStatSlot("maxAlliesHit", ability::getMaxAlliesHit, ability::setMaxAlliesHit);
        intStatSlot("maxEnemiesHit", ability::getMaxEnemiesHit, ability::setMaxEnemiesHit);
        intStatSlot("ticksBetweenDot", ability::getTicksBetweenDot, ability::setTicksBetweenDot);
    }
}
