package com.ebicep.warlords.pve.upgrades.shaman.spiritguard;

import com.ebicep.warlords.abilities.SpiritLink;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class SpiritLinkBranch extends AbstractUpgradeBranch<SpiritLink> {

    int bounceRange = ability.getBounceRange();

    @Override
    public void runOnce() {
        Value.RangedValueCritable damage = ability.getDamageValues().getLinkDamage();
        damage.min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .2f);
        damage.max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .2f);
    }

    public SpiritLinkBranch(AbilityTree abilityTree, SpiritLink ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setAdditionalBounces(ability.getAdditionalBounces() + 1);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.setAdditionalBounces(ability.getAdditionalBounces() + 2);
            ability.setDamageReductionDuration(ability.getDamageReductionDuration() * 2);
        });
    }

    @Override
    protected void registerSlots() {
        slot("bounceRange", () -> UpgradeSlot.intStat(UpgradeCategory.HITBOX, "+{v} Bounce Block Radius", ability::getBounceRange, ability::setBounceRange));
    }
}
