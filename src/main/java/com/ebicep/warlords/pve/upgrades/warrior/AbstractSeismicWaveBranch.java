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
        slot("waveSize", () -> UpgradeSlot.all(
                UpgradeSlot.intStat(ability::getWaveLength, ability::setWaveLength),
                UpgradeSlot.intStat(ability::getWaveWidth, ability::setWaveWidth)
        ));
        statSlot("waveKnockback", ability::getVelocity, ability::setVelocity);
    }
}
