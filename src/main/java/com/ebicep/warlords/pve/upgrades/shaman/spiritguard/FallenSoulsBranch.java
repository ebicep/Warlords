package com.ebicep.warlords.pve.upgrades.shaman.spiritguard;

import com.ebicep.warlords.abilities.FallenSouls;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class FallenSoulsBranch extends AbstractUpgradeBranch<FallenSouls> {

    public FallenSoulsBranch(AbilityTree abilityTree, FallenSouls ability) {
        super(abilityTree, ability);
    }

    public static class SoulFeast {
        private final float reductionPerHit;
        private final float maxReduction;
        private float damageMultiplier;

        /**
         * @param reductionPerHit percent less damage per hit
         * @param maxReduction    percent less damage at most
         */
        public SoulFeast(float reductionPerHit, float maxReduction) {
            this.reductionPerHit = reductionPerHit / 100;
            this.maxReduction = maxReduction / 100;
            this.damageMultiplier = 1 - this.reductionPerHit;
        }

        public float getDamageMultiplier() {
            return damageMultiplier;
        }

        public void reduce() {
            damageMultiplier = Math.max(1 - maxReduction, damageMultiplier - reductionPerHit);
        }
    }

    @Override
    protected void registerSlots() {
        damageSlot("fallenSoulDamage", ability.getDamageValues().getFallenSoulDamage());
        addSlot("maxHealth", abilityTree.getWarlordsPlayer().getHealth());
    }
}
