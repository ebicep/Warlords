package com.ebicep.warlords.pve.upgrades.warrior.berserker;

import com.ebicep.warlords.abilities.BloodLust;
import com.ebicep.warlords.abilities.WoundingStrikeBerserker;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class WoundingStrikeBranchBerserker extends AbstractUpgradeBranch<WoundingStrikeBerserker> {

    public WoundingStrikeBranchBerserker(AbilityTree abilityTree, WoundingStrikeBerserker ability) {
        super(abilityTree, ability);

        masterUpgrade2 = masterEffect(() -> {
            abilityTree.getWarlordsPlayer().doOnStaticAbility(BloodLust.class, bloodLust -> {
                bloodLust.setDamageConvertPercent(bloodLust.getDamageConvertPercent() - (int) ability.master2Value("bloodLustHealingReduction"));
            });
        });
    }

    @Override
    protected void registerSlots() {
        damageSlot("strikeDamage", ability.getDamageValues().getStrikeDamage());
        slot("woundingPercent", UpgradeCategory.HEALING, "{v}% Wounding", () -> UpgradeSlot.modifier(ability.getWounding(), FloatModifiable.ModifierType.ADDITIVE, 1));
    }
}
