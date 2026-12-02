package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.AbilityStats;
import com.ebicep.warlords.abilities.internal.AbstractAbility;
import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.abilities.internal.AbstractAbilityStats;
import com.ebicep.warlords.abilities.internal.icon.PurpleAbilityIcon;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.util.warlords.Utils;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

public class TimeSurge extends AbstractAbility implements PurpleAbilityIcon, AbilityStats<TimeSurge, TimeSurge.TimeSurgeStats> {

    private TimeSurgeStats stats = new TimeSurgeStats();
    protected float healPercentage = 30;
    protected float speedPercentage = 30;
    protected int speedTickDuration = 50;

    public TimeSurge() {
        super(AbstractAbilityBuilder.create("timeSurge").pvp());
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.healPercentage = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("healPercentage"), float.class);
        this.speedPercentage = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("speedPercentage"), float.class);
        this.speedTickDuration = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("speedTickDuration"), int.class);
    }

    @Override
    public List<Object> getDescriptionVariables() {
        return List.of(healPercentage, speedPercentage, speedTickDuration);
    }


    @Override
    protected boolean onActivateInternal(@Nonnull WarlordsEntity wp) {
        Utils.playGlobalSound(wp.getLocation(), "mage.timewarp.activation", 3, 1);
        wp.addSpeedModifier(wp, name, speedPercentage, speedTickDuration);
        wp.addInstance(InstanceBuilder
                .healing()
                .ability(this)
                .source(wp)
                .value(wp.getMaxHealth() * (healPercentage / 100f))
        );
        return true;
    }

    @Override
    public TimeSurgeStats getAbilityStats() {
        return stats;
    }

    public float getHealPercentage() {
        return healPercentage;
    }

    public void setHealPercentage(float healPercentage) {
        this.healPercentage = healPercentage;
    }

    public float getSpeedPercentage() {
        return speedPercentage;
    }

    public void setSpeedPercentage(float speedPercentage) {
        this.speedPercentage = speedPercentage;
    }

    public int getSpeedTickDuration() {
        return speedTickDuration;
    }

    public static class TimeSurgeStats extends AbstractAbilityStats<TimeSurge, TimeSurge.TimeSurgeStats> {

        @Override
        public Class<TimeSurge.TimeSurgeStats> getClazz() {
            return TimeSurge.TimeSurgeStats.class;
        }

        @Override
        public List<AbilityStatDisplay> getStatsDisplay() {
            List<AbilityStatDisplay> statsDisplay = new ArrayList<>(super.getStatsDisplay());
            return statsDisplay;
        }

        @Override
        public TimeSurge.TimeSurgeStats merge(TimeSurge.TimeSurgeStats other, int multiplier) {
            TimeSurge.TimeSurgeStats stats = super.merge(other, multiplier);
            return stats;
        }

        @Override
        public TimeSurge.TimeSurgeStats create() {
            return new TimeSurge.TimeSurgeStats();
        }

    }


}
