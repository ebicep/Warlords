package com.ebicep.warlords.pve.upgrades.warrior.defender;

import com.ebicep.warlords.abilities.internal.AbstractSeismicWave;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.warrior.AbstractSeismicWaveBranch;

public class SeismicWaveBranchDefender extends AbstractSeismicWaveBranch {

    public SeismicWaveBranchDefender(AbilityTree abilityTree, AbstractSeismicWave ability) {
        super(abilityTree, ability);

        masterUpgrade2 = masterEffect(() -> {
            ability.setWaveLength((int) (ability.getWaveLength() * 2.5f));
            ability.setWaveWidth((int) (ability.getWaveWidth() * 2.5f));
        });
    }
}
