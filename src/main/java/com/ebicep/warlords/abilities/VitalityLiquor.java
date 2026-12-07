package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.*;
import com.ebicep.warlords.abilities.internal.icon.PurpleAbilityIcon;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.effects.FallingBlockWaveEffect;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownFilter;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.rogue.apothecary.VitalityLiquorBranch;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.springframework.data.mongodb.core.mapping.Field;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

public class VitalityLiquor extends AbstractAbility implements PurpleAbilityIcon, Heals<VitalityLiquor.HealingValues>, AbilityStats<VitalityLiquor, VitalityLiquor.VitalityLiquorStats> {

    private final VitalityLiquorStats stats = new VitalityLiquorStats();
    private final HealingValues healingValues = new HealingValues();
    private int duration = 3;
    private int vitalityRange = 8;
    private int energyPerSecond = 15;
    private FloatModifiable masterSlowPercent;
    private FloatModifiable masterSlowTicks;
    private FloatModifiable master2SpeedPercent;

    public VitalityLiquor() {
        super(AbstractAbilityBuilder.create("vitalityLiquor").pvp());
    }

    public VitalityLiquor(AbstractAbilityBuilder builder) {
        super(builder);
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.duration = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("duration"), int.class);
        this.vitalityRange = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("vitalityRange"), int.class);
        this.energyPerSecond = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("energyPerSecond"), int.class);
        this.masterSlowPercent = loadUpgradeValue("master.slowPercent");
        this.masterSlowTicks = loadUpgradeValue("master.slowTicks");
        this.master2SpeedPercent = loadUpgradeValue("master2.speedPercent");
    }

    @Override
    protected boolean onActivateInternal(@Nonnull WarlordsEntity wp) {
        Utils.playGlobalSound(wp.getLocation(), Sound.BLOCK_GLASS_BREAK, 2, 0.1f);
        Utils.playGlobalSound(wp.getLocation(), Sound.ENTITY_BLAZE_DEATH, 2, 0.7f);
        FallingBlockWaveEffect.create(wp.getLocation(), vitalityRange, 6, Material.BIRCH_SAPLING);
        wp.addInstance(InstanceBuilder.healing().ability(this).source(wp).value(healingValues.liquorHealing));
        for (WarlordsEntity teammate : PlayerFilter.entitiesAround(wp, vitalityRange, vitalityRange, vitalityRange).aliveTeammatesOfExcludingSelf(wp)) {
            teammate.addInstance(InstanceBuilder.healing().ability(this).source(wp).value(healingValues.liquorHealing));
            if (pveMasterUpgrade2) {
                teammate.addSpeedModifier(wp, "Medicinal Brew", master2SpeedPercent.getCalculatedValue(), duration * 20);
            }
        }
        for (WarlordsEntity enemy : PlayerFilter.entitiesAround(wp, vitalityRange, vitalityRange, vitalityRange).aliveEnemiesOf(wp)) {
            if (pveMasterUpgrade) {
                enemy.addSpeedModifier(wp, "Vitality Slowness", -masterSlowPercent.getCalculatedValue(), masterSlowTicks.getRoundedValue());
            }
            new CooldownFilter<>(enemy, RegularCooldown.class)
                    .filterCooldownClass(Leech.LeechData.class)
                    .filterCooldownFrom(wp)
                    .findAny()
                    .ifPresent(regularCooldown -> {
                        Utils.playGlobalSound(enemy.getLocation(), Sound.BLOCK_GLASS_BREAK, 2, 0.6f);
                        EffectUtils.playFirework(enemy.getLocation(),
                                FireworkEffect.builder().withColor(Color.ORANGE).with(FireworkEffect.Type.STAR).build()
                        );
                        new GameRunnable(wp.getGame()) {

                            @Override
                            public void run() {
                                for (WarlordsEntity allyTarget : PlayerFilter.entitiesAround(enemy, 6, 6, 6)
                                                                             .aliveTeammatesOf(wp)
                                                                             .closestFirst(enemy)
                                                                             .limit(2)
                                ) {
                                    stats.numberOfAdditionalWaves++;
                                    allyTarget.addInstance(InstanceBuilder.healing()
                                                                          .ability(VitalityLiquor.this)
                                                                          .source(wp)
                                                                          .value(healingValues.waveHealing));
                                    allyTarget.getCooldownManager().removeCooldown(VitalityLiquor.class, false);
                                    allyTarget.getCooldownManager().addCooldown(new RegularCooldown<>(
                                            "Vitality Liquor",
                                            "VITAL",
                                            VitalityLiquor.class,
                                            null,
                                            wp,
                                            CooldownTypes.BUFF,
                                            cooldownManager -> {
                                            },
                                            duration * 20
                                    ).addModifier(Modifier.ENERGY_GAIN_PER_TICK, energyGainPerTick ->
                                            energyGainPerTick.addModifier(FloatModifiable.ModifierType.ADDITIVE, "Vitality Liquor", energyPerSecond / 20f)
                                    ));
                                }
                            }
                        }.runTaskLater(5);
                    });
        }
        return true;
    }

    @Override
    public List<Object> getDescriptionVariables() {
        return List.of(healingValues.liquorHealing, healingValues.waveHealing, energyPerSecond, (float) duration);
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(
                masterStat("vitalityRange"),
                masterStat("energyDuration"),
                masterSlowPercent,
                masterSlowTicks.getRoundedValue()
        );
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2Stat("energyDuration"), master2SpeedPercent);
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new VitalityLiquorBranch(abilityTree, this);
    }

    @Override
    public HealingValues getHealValues() {
        return healingValues;
    }

    @Override
    public VitalityLiquorStats getAbilityStats() {
        return stats;
    }

    public int getEnergyPerSecond() {
        return energyPerSecond;
    }

    public void setEnergyPerSecond(int energyPerSecond) {
        this.energyPerSecond = energyPerSecond;
    }

    public int getVitalityRange() {
        return vitalityRange;
    }

    public void setVitalityRange(int vitalityRange) {
        this.vitalityRange = vitalityRange;
    }

    public int getDuration() {
        return duration;
    }

    public void setDuration(int duration) {
        this.duration = duration;
    }

    public FloatModifiable getMasterSlowPercent() {
        return masterSlowPercent;
    }

    public FloatModifiable getMasterSlowTicks() {
        return masterSlowTicks;
    }

    public FloatModifiable getMaster2SpeedPercent() {
        return master2SpeedPercent;
    }

    public static class HealingValues implements Value.ValueHolder {

        private Value.RangedValueCritable liquorHealing = new Value.RangedValueCritable(359, 485, 25, 175);

        private Value.RangedValueCritable waveHealing = new Value.RangedValueCritable(268, 324, 25, 175);

        private List<Value> values = List.of(liquorHealing, waveHealing);

        @Override
        public List<Value> getValues() {
            return values;
        }

        @Override
        public void init(AbstractAbilityBuilder builder) {
            this.liquorHealing = ConfigManager.getAbilityConfigValue(builder.getNamespaces(),
                    builder.getAppendedFieldNameHealing("liquorHealing"),
                    Value.RangedValueCritable.class
            );
            this.waveHealing = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldNameHealing("waveHealing"), Value.RangedValueCritable.class);
            this.values = List.of(liquorHealing, waveHealing);
        }

        public Value.RangedValueCritable getLiquorHealing() {
            return liquorHealing;
        }

        public Value.RangedValueCritable getWaveHealing() {
            return waveHealing;
        }

    }

    public static class VitalityLiquorStats extends AbstractAbilityStats<VitalityLiquor, VitalityLiquorStats> {

        @Field("number_of_additional_waves")
        private int numberOfAdditionalWaves = 0;

        @Override
        public Class<VitalityLiquorStats> getClazz() {
            return VitalityLiquorStats.class;
        }

        @Override
        public List<AbilityStatDisplay> getStatsDisplay() {
            List<AbilityStatDisplay> statsDisplay = new ArrayList<>(super.getStatsDisplay());
            statsDisplay.add(new AbilityStatDisplay("Number of Additional Waves", numberOfAdditionalWaves));
            return statsDisplay;
        }

        @Override
        public VitalityLiquorStats merge(VitalityLiquorStats other, int multiplier) {
            VitalityLiquorStats stats = super.merge(other, multiplier);
            stats.numberOfAdditionalWaves = this.numberOfAdditionalWaves + other.numberOfAdditionalWaves * multiplier;
            return stats;
        }

        @Override
        public VitalityLiquorStats create() {
            return new VitalityLiquorStats();
        }

    }

}
