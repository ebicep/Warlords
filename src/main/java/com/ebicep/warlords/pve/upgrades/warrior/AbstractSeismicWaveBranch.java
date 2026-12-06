package com.ebicep.warlords.pve.upgrades.warrior;

import com.ebicep.warlords.abilities.internal.AbstractSeismicWave;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.UpgradeSlot;

public abstract class AbstractSeismicWaveBranch extends AbstractUpgradeBranch<AbstractSeismicWave> {

    public AbstractSeismicWaveBranch(AbilityTree abilityTree, AbstractSeismicWave ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("waveDamage", ability.getWaveDamage());
        slot("size", () -> UpgradeSlot.all(
                null,
                null,
                UpgradeSlot.intStat(null, null, ability::getWaveLength, ability::setWaveLength),
                UpgradeSlot.intStat(null, null, ability::getWaveWidth, ability::setWaveWidth)
        ));
        statSlot("velocity", ability::getVelocity, ability::setVelocity);
    }
}
