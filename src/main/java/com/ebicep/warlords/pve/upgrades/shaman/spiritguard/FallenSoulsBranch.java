package com.ebicep.warlords.pve.upgrades.shaman.spiritguard;

import com.ebicep.warlords.abilities.FallenSouls;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class FallenSoulsBranch extends AbstractUpgradeBranch<FallenSouls> {

    @Override
    public void runOnce() {
        abilityTree.getWarlordsPlayer().getHealth().addModifier(FloatModifiable.ModifierType.ADDITIVE, "PvE (Base)", 300);
    }

    public FallenSoulsBranch(AbilityTree abilityTree, FallenSouls ability) {
        super(abilityTree, ability);
    }

    public static class SoulFeast {
        private float damageMultiplier = 0.975f;

        public float getDamageMultiplier() {
            return damageMultiplier;
        }

        public void reduce() {
            damageMultiplier = Math.max(0.75f, damageMultiplier - 0.025f);
        }
    }

    @Override
    protected void registerSlots() {
        damageSlot("fallenSoulDamage", ability.getDamageValues().getFallenSoulDamage());
    }
}
