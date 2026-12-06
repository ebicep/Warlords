package com.ebicep.warlords.pve.upgrades.shaman.spiritguard;

import com.ebicep.warlords.abilities.DeathsDebt;
import com.ebicep.warlords.pve.upgrades.*;

public class DeathsDebtBranch extends AbstractUpgradeBranch<DeathsDebt> {

    int radius = ability.getDebtRadius();

    @Override
    public void runOnce() {
        ability.setDelayedDamageTaken(50);
    }

    public DeathsDebtBranch(AbilityTree abilityTree, DeathsDebt ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setDamagePercent(0);
            ability.setDelayedDamageTaken(5);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.setDelayedDamageTaken(ability.getDelayedDamageTaken() - 40);
            ability.setDamagePercent(ability.getDamagePercent() * 1.5f);
        });
    }

    @Override
    protected void registerSlots() {
        slot("radius", () -> UpgradeSlot.all(
                UpgradeCategory.HITBOX,
                "+{v} Block Radius",
                UpgradeSlot.intStat(UpgradeCategory.HITBOX, "", ability::getDebtRadius, ability::setDebtRadius),
                UpgradeSlot.intStat(UpgradeCategory.HITBOX, "", ability::getRespiteRadius, ability::setRespiteRadius)
        ));
    }
}
