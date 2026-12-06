package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.PassiveCounter;
import com.ebicep.warlords.util.warlords.GameRunnable;
import org.springframework.data.annotation.Transient;

import java.util.List;
import java.util.UUID;

public class LegendaryGradient extends AbstractLegendaryWeapon implements PassiveCounter {

    @Transient
    private int lowHealthRegenIntervalTicks;

    @Transient
    private int regenIntervalTicks;
    @Transient
    private float regenPercent;
    @Transient
    private float regenPercentPerLevel;
    @Transient
    private float lowHealthThresholdPercent;
    @Transient
    private float lowHealthThresholdPercentPerLevel;

    @Transient
    private int tickCountdown = 0;

    public LegendaryGradient() {
    }

    public LegendaryGradient(UUID uuid) {
        super(uuid);
    }

    public LegendaryGradient(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);
        int interval = regenIntervalTicks;
        this.tickCountdown = interval;
        new GameRunnable(player.getGame()) {

            @Override
            public void run() {
                if (player.isDead()) {
                    tickCountdown = interval;
                    return;
                }
                tickCountdown--;
                if (tickCountdown <= 0) {
                    tickCountdown = interval;
                    float healValue = player.getMaxHealth() * ((regenPercent + regenPercentPerLevel * getTitleLevel()) / 100f);
                    float lowHealthThreshold = player.getMaxHealth() * ((lowHealthThresholdPercent + lowHealthThresholdPercentPerLevel * getTitleLevel()) / 100f);
                    if (player.getCurrentHealth() < lowHealthThreshold) {
                        healValue *= 2;
                        tickCountdown = lowHealthRegenIntervalTicks;
                    }

                    player.addInstance(InstanceBuilder
                            .healing()
                            .cause("Gradient")
                            .source(player)
                            .value(healValue)
                    );
                }
            }
        }.runTaskTimer(0, 1);
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        regenIntervalTicks = getValue("regenIntervalTicks", int.class);
        regenPercent = getValue("regenPercent", float.class);
        regenPercentPerLevel = getValue("regenPercentPerLevel", float.class);
        lowHealthThresholdPercent = getValue("lowHealthThresholdPercent", float.class);
        lowHealthThresholdPercentPerLevel = getValue("lowHealthThresholdPercentPerLevel", float.class);
        lowHealthRegenIntervalTicks = getValue("lowHealthRegenIntervalTicks", int.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                regenPercent + regenPercentPerLevel * titleLevel,
                regenIntervalTicks,
                lowHealthThresholdPercent + lowHealthThresholdPercentPerLevel * titleLevel,
                lowHealthRegenIntervalTicks
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.GRADIENT;
    }

    @Override
    public int getCounter() {
        return tickCountdown / 20;
    }
}
