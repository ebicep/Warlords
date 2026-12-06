package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.AbilityStats;
import com.ebicep.warlords.abilities.internal.AbstractAbility;
import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.abilities.internal.AbstractAbilityStats;
import com.ebicep.warlords.player.ingame.WarlordsEntity;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

public class Temp extends AbstractAbility implements AbilityStats<Temp, Temp.TempStats> {

    private final TempStats stats = new TempStats();

    public Temp() {
        super(AbstractAbilityBuilder.create("placeholderAbility").pvp());
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
    }

    @Override
    protected boolean onActivateInternal(@Nonnull WarlordsEntity wp) {
        return true;
    }

    @Override
    public TempStats getAbilityStats() {
        return stats;
    }

    public static class TempStats extends AbstractAbilityStats<Temp, TempStats> {

        @Override
        public Class<TempStats> getClazz() {
            return TempStats.class;
        }

        @Override
        public List<AbilityStatDisplay> getStatsDisplay() {
            List<AbilityStatDisplay> statsDisplay = new ArrayList<>(super.getStatsDisplay());
            return statsDisplay;
        }

        @Override
        public TempStats merge(TempStats other, int multiplier) {
            TempStats stats = super.merge(other, multiplier);
            return stats;
        }

        @Override
        public TempStats create() {
            return new TempStats();
        }

    }

}
