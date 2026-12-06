package com.ebicep.warlords.pve.upgrades.mage.pyromancer;

import com.ebicep.warlords.abilities.Fireball;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

/**
 * Trees and master upgrades come from the UPGRADE_TREES config ("fireball").
 */
public class FireballBranch extends AbstractUpgradeBranch<Fireball> {

    public FireballBranch(AbilityTree abilityTree, Fireball ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("fireballDamage", ability.getDamageValues().getFireballDamage());
        projectileSpeedSlot(ability.getProjectileSpeed());
        statSlot("directHitMultiplier", ability::getDirectHitMultiplier, ability::setDirectHitMultiplier);
        intStatSlot("shotsFired", ability::getShotsFiredAtATime, ability::setShotsFiredAtATime);
        variable("igniteDamage", () -> ability.getDamageValues().getIgniteDamage());
    }
}
