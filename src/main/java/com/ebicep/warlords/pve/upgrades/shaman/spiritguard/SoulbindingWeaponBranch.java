package com.ebicep.warlords.pve.upgrades.shaman.spiritguard;

import com.ebicep.warlords.abilities.Soulbinding;
import com.ebicep.warlords.pve.upgrades.*;

public class SoulbindingWeaponBranch extends AbstractUpgradeBranch<Soulbinding> {

    @Override
    public void runOnce() {
        ability.setAllyCooldownReduction(.5f);
    }

    public SoulbindingWeaponBranch(AbilityTree abilityTree, Soulbinding ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setAllyCooldownReduction(ability.getAllyCooldownReduction() + 0.3f);
            ability.setMaxAlliesHit(ability.getMaxAlliesHit() + 2);
        });
    }

    @Override
    protected void registerSlots() {
        tickDurationSlot("bindDuration", UpgradeCategory.DURATION, "+{v}s Bind Duration", ability::getBindDuration, ability::setBindDuration);
    }
}
