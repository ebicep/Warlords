package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.abilities.internal.AbstractEnergySeer;
import com.ebicep.warlords.abilities.internal.Heals;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.arcanist.sentinel.EnergySeerBranchSentinel;

import java.util.ArrayList;
import java.util.List;

public class EnergySeerSentinel extends AbstractEnergySeer<AbstractEnergySeer.EnergySeerData> implements Heals<EnergySeerSentinel.HealingValues> {

    private int damageResistance = 5;

    public EnergySeerSentinel() {
        super(AbstractAbilityBuilder.create("energySeerSentinel").pvp());
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.damageResistance = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("damageResistance"), int.class);
    }

    @Override
    public EnergySeerData getDataObject() {
        return new EnergySeerData();
    }

    @Override
    public Class<EnergySeerData> getDataClass() {
        return EnergySeerData.class;
    }

    @Override
    public List<Object> getDescriptionVariables() {
        if (inPve) {
            List<Object> variables = new ArrayList<>();
            variables.add(damageResistance);
            variables.addAll(getSharedEnergySeerDescriptionVariables());
            return variables;
        }
        return getSharedEnergySeerDescriptionVariables();
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(masterStat("damageResistance"), masterStat("energyRestore"));
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2Stat("duration"), -master2Percent("cooldown"));
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new EnergySeerBranchSentinel(abilityTree, this);
    }

    public int getDamageResistance() {
        return damageResistance;
    }

    public void setDamageResistance(int damageResistance) {
        this.damageResistance = damageResistance;
    }

}
