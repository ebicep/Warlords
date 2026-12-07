package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.*;
import com.ebicep.warlords.abilities.internal.icon.PurpleAbilityIcon;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.effects.FallingBlockWaveEffect;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownUtils;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.rogue.apothecary.VitalityConcoctionBranch;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.PlayerFilterGeneric;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.event.Listener;

import javax.annotation.Nonnull;
import java.util.*;

public class VitalityConcoction extends AbstractAbility implements PurpleAbilityIcon, Duration, AbilityStats<VitalityConcoction, VitalityConcoction.VitalityConcoctionStats> {

    private final VitalityConcoctionStats stats = new VitalityConcoctionStats();
    private int tickDuration = 15;
    private int damageResistance = 80;
    private int speedBoost = 150;
    private float leechRadius = 3;
    private FloatModifiable masterAllyEffectPercent;
    private FloatModifiable masterAllyDurationMultiplier;
    private Value.RangedValue masterHealing;
    private FloatModifiable masterAllyRadius;
    private FloatModifiable master2EnergyCostReductionPercent;

    public VitalityConcoction() {
        super(AbstractAbilityBuilder.create("vitalityConcoction").pvp());
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.tickDuration = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("tickDuration"), int.class);
        this.damageResistance = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("damageResistance"), int.class);
        this.speedBoost = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("speedBoost"), int.class);
        this.leechRadius = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("leechRadius"), float.class);
        this.masterAllyEffectPercent = loadUpgradeValue("master.allyEffectPercent");
        this.masterAllyDurationMultiplier = loadUpgradeValue("master.allyDurationMultiplier");
        this.masterHealing = loadUpgradeRange("master.healing");
        this.masterAllyRadius = loadUpgradeValue("master.allyRadius");
        this.master2EnergyCostReductionPercent = loadUpgradeValue("master2.energyCostReductionPercent");
    }

    @Override
    protected boolean onActivateInternal(@Nonnull WarlordsEntity wp) {
        Utils.playGlobalSound(wp.getLocation(), Sound.BLOCK_GLASS_BREAK, 2, 0.1f);
        Utils.playGlobalSound(wp.getLocation(), Sound.ENTITY_BLAZE_DEATH, 2, 0.7f);
        wp.setFlagPickCooldown(1);
        FallingBlockWaveEffect.create(wp.getLocation(), 4, 6, Material.BIRCH_SAPLING);
        List<FloatModifiable.FloatModifier> modifiers = new ArrayList<>();
        if (pveMasterUpgrade2) {
            wp.doOnStaticAbility(ImpalingStrike.class, impalingStrike -> {
                modifiers.add(impalingStrike.getEnergyCost().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Concoction Party", -master2EnergyCostReductionPercent.getCalculatedValue() / 100));
                    }
            );
        }
        wp.getCooldownManager().removeDebuffCooldowns();
        wp.addSpeedModifier(wp, name, speedBoost, tickDuration);
        Set<WarlordsEntity> leeched = new HashSet<>();
        RegularCooldown<VitalityConcoction> cooldown = new RegularCooldown<>(
                name,
                "STIM",
                VitalityConcoction.class,
                null,
                wp,
                CooldownTypes.ABILITY,
                cooldownManager -> {
                },
                cooldownManager -> {
                    modifiers.forEach(FloatModifiable.FloatModifier::forceEnd);
                },
                tickDuration,
                Collections.singletonList((cooldown2, ticksLeft, ticksElapsed) -> {
                    if (ticksElapsed % 3 == 0) {
                        PlayerFilter.entitiesAround(wp, leechRadius, leechRadius, leechRadius)
                                    .aliveEnemiesOf(wp)
                                    .excluding(leeched)
                                    .forEach(warlordsEntity -> {
                                        leeched.add(warlordsEntity);
                                        Leech.giveLeechCooldown(Leech.LeechInstance
                                                .create(wp, warlordsEntity)
                                                .withImpalingStrike()
                                        );
                                    });
                    }
                })
        ) {

            @Override
            protected Listener getListener() {
                return CooldownUtils.getPartialDebuffImmunityListener(wp);
            }

        };
        cooldown.addModifier(Modifier.MODIFY_INCOMING_DAMAGE_AFTER_INTERVENE, (event, currentDamageValue) -> {
            currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name, convertToDivisionDecimal(damageResistance));
                }
        );
        wp.getCooldownManager().addCooldown(cooldown);

        if (pveMasterUpgrade) {
            for (WarlordsEntity we : PlayerFilterGeneric
                    .entitiesAround(wp, masterAllyRadius.getCalculatedValue(), masterAllyRadius.getCalculatedValue(), masterAllyRadius.getCalculatedValue())
                    .aliveTeammatesOfExcludingSelf(wp)
            ) {
                EffectUtils.playParticleLinkAnimation(wp.getLocation(), we.getLocation(), Particle.SCULK_SOUL);
                we.getCooldownManager().removeDebuffCooldowns();
                we.addSpeedModifier(wp, name + " Allies", speedBoost * masterAllyEffectPercent.getCalculatedValue() / 100, Math.round(tickDuration * masterAllyDurationMultiplier.getCalculatedValue()));
                we.getCooldownManager().addCooldown(new RegularCooldown<>(
                        name,
                        "STIM ALLIES",
                        VitalityConcoction.class,
                        null,
                        wp,
                        CooldownTypes.ABILITY,
                        cooldownManager -> {
                        },
                        cooldownManager -> {
                            modifiers.forEach(FloatModifiable.FloatModifier::forceEnd);
                        },
                        Math.round(tickDuration * masterAllyDurationMultiplier.getCalculatedValue()),
                        Collections.singletonList((cooldown2, ticksLeft, ticksElapsed) -> {
                            if (ticksElapsed % 3 == 0) {
                                PlayerFilter.entitiesAround(we, leechRadius, leechRadius, leechRadius)
                                            .aliveEnemiesOf(we)
                                            .excluding(leeched)
                                            .forEach(warlordsEntity -> {
                                                leeched.add(warlordsEntity);
                                                Leech.giveLeechCooldown(Leech.LeechInstance
                                                        .create(we, warlordsEntity)
                                                        .withImpalingStrike()
                                                );
                                            });
                            }
                        })
                ) {

                    @Override
                    protected Listener getListener() {
                        return CooldownUtils.getPartialDebuffImmunityListener(we);
                    }

                }.addModifier(Modifier.MODIFY_INCOMING_DAMAGE_AFTER_INTERVENE, (event, currentDamageValue) -> {
                    currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name, convertToDivisionDecimal(damageResistance * masterAllyEffectPercent.getCalculatedValue() / 100));
                        }
                ));
                we.addInstance(InstanceBuilder
                        .healing()
                        .ability(this)
                        .source(wp)
                        .min(masterHealing.getMinValue())
                        .max(masterHealing.getMaxValue())
                );
            }
        }
        return true;
    }

    @Override
    public List<Object> getDescriptionVariables() {
        return List.of(speedBoost, damageResistance, tickDuration, leechRadius);
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(masterAllyEffectPercent, masterAllyDurationMultiplier, masterHealing, masterAllyRadius);
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2EnergyCostReductionPercent);
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new VitalityConcoctionBranch(abilityTree, this);
    }

    @Override
    public int getTickDuration() {
        return tickDuration;
    }

    @Override
    public void setTickDuration(int tickDuration) {
        this.tickDuration = tickDuration;
    }

    @Override
    public VitalityConcoctionStats getAbilityStats() {
        return stats;
    }

    public int getDamageResistance() {
        return damageResistance;
    }

    public void setDamageResistance(int damageResistance) {
        this.damageResistance = damageResistance;
    }

    public int getSpeedBoost() {
        return speedBoost;
    }

    public void setSpeedBoost(int speedBoost) {
        this.speedBoost = speedBoost;
    }

    public FloatModifiable getMasterAllyEffectPercent() {
        return masterAllyEffectPercent;
    }

    public FloatModifiable getMasterAllyDurationMultiplier() {
        return masterAllyDurationMultiplier;
    }

    public Value.RangedValue getMasterHealing() {
        return masterHealing;
    }

    public FloatModifiable getMasterAllyRadius() {
        return masterAllyRadius;
    }

    public FloatModifiable getMaster2EnergyCostReductionPercent() {
        return master2EnergyCostReductionPercent;
    }

    public static class VitalityConcoctionStats extends AbstractAbilityStats<VitalityConcoction, VitalityConcoctionStats> {

        @Override
        public Class<VitalityConcoctionStats> getClazz() {
            return VitalityConcoctionStats.class;
        }

        @Override
        public List<AbilityStatDisplay> getStatsDisplay() {
            List<AbilityStatDisplay> statsDisplay = new ArrayList<>(super.getStatsDisplay());
            return statsDisplay;
        }

        @Override
        public VitalityConcoctionStats merge(VitalityConcoctionStats other, int multiplier) {
            VitalityConcoctionStats stats = super.merge(other, multiplier);
            return stats;
        }

        @Override
        public VitalityConcoctionStats create() {
            return new VitalityConcoctionStats();
        }

    }

}
