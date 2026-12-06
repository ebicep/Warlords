package com.ebicep.warlords.pve.upgrades.arcanist.conjurer;

import com.ebicep.warlords.abilities.PoisonousHex;
import com.ebicep.warlords.pve.upgrades.*;

public class PoisonousHexBranch extends AbstractUpgradeBranch<PoisonousHex> {

    public PoisonousHexBranch(AbilityTree abilityTree, PoisonousHex ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("hexDamage", ability.getDamageValues().getHexDamage());
        projectileSpeedSlot(ability.getProjectileSpeed());
        intStatSlot("maxEnemiesHit", ability::getMaxEnemiesHit, ability::setMaxEnemiesHit);
        intStatSlot("ticksBetweenDot", ability::getTicksBetweenDot, ability::setTicksBetweenDot);
        intStatSlot("maxStacks", ability::getMaxStacks, ability::setMaxStacks);
    }
}
