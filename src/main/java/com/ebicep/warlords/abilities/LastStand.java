package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.*;
import com.ebicep.warlords.abilities.internal.icon.OrangeAbilityIcon;
import com.ebicep.warlords.achievements.types.ChallengeAchievements;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsNPC;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.player.ingame.instances.InstanceFlags;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.warrior.defender.LastStandBranch;
import com.ebicep.warlords.util.bukkit.Matrix4d;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.springframework.data.mongodb.core.mapping.Field;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LastStand extends AbstractAbility implements OrangeAbilityIcon, Duration, AbilityStats<LastStand, LastStand.LastStandStats> {

    private final LastStandStats stats = new LastStandStats();
    private int radius = 7;
    private int selfTickDuration = 240;
    private int allyTickDuration = 120;
    private int selfDamageReductionPercent = 35;
    private int teammateDamageReductionPercent = 35;
    private FloatModifiable masterKnockbackReductionPercent;
    private FloatModifiable master2AbilityCooldownReductionPercent;
    private FloatModifiable master2SeismicWaveEnergyCost;

    public LastStand() {
        super(AbstractAbilityBuilder.create("lastStand").pvp());
    }

    public LastStand(AbstractAbilityBuilder builder) {
        super(builder);
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.radius = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("radius"), int.class);
        this.selfTickDuration = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("selfTickDuration"), int.class);
        this.allyTickDuration = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("allyTickDuration"), int.class);
        this.selfDamageReductionPercent = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("selfDamageReductionPercent"), int.class);
        this.teammateDamageReductionPercent = ConfigManager.getAbilityConfigValue(builder.getNamespaces(),
                builder.getAppendedFieldName("teammateDamageReductionPercent"),
                int.class
        );
        this.masterKnockbackReductionPercent = loadUpgradeValue("master.knockbackReductionPercent");
        this.master2AbilityCooldownReductionPercent = loadUpgradeValue("master2.abilityCooldownReductionPercent");
        this.master2SeismicWaveEnergyCost = loadUpgradeValue("master2.seismicWaveEnergyCost");
    }

    public static void playActivationSound(WarlordsEntity wp) {
        Utils.playGlobalSound(wp.getLocation(), "warrior.laststand.activation", 2, 1);
    }

    public static void playActivationParticles(WarlordsEntity wp, int radius) {
        Location loc = wp.getEyeLocation();
        loc.setPitch(0);
        loc.setYaw(0);
        Matrix4d matrix = new Matrix4d();
        int distance = radius / 2;
        for (int i = 0; i < distance; i++) {
            loc.setYaw(loc.getYaw() + 360F / distance);
            matrix.updateFromLocation(loc);
            for (int c = 0; c < 20; c++) {
                double angle = c / 20D * Math.PI * 2;
                double width = 1.2;
                EffectUtils.displayParticle(
                        Particle.FLAME,
                        matrix.translateVector(wp.getWorld(), distance, Math.sin(angle) * width, Math.cos(angle) * width),
                        1,
                        0,
                        0,
                        0,
                        0
                );
            }
            for (int c = 0; c < 10; c++) {
                double width = 0.6;
                double angle = c / 10D * Math.PI * 2;
                EffectUtils.displayParticle(
                        Particle.DUST,
                        matrix.translateVector(wp.getWorld(), distance, Math.sin(angle) * width, Math.cos(angle) * width),
                        1,
                        0,
                        0,
                        0,
                        0,
                        new Particle.DustOptions(Color.fromRGB(255, 0, 0), 1)
                );
            }
        }
    }

    @Override
    protected boolean onActivateInternal(@Nonnull WarlordsEntity wp) {
        playActivationSound(wp);
        LastStandData data = new LastStandData();
        List<FloatModifiable.FloatModifier> modifiers = new ArrayList<>();
        if (pveMasterUpgrade2) {
            for (SeismicWaveDefender ability : wp.getAbilitiesMatching(SeismicWaveDefender.class)) {
                modifiers.add(ability.getCooldown().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Enduring Defense", 1 - master2AbilityCooldownReductionPercent.getCalculatedValue() / 100));
                modifiers.add(ability.getEnergyCost().addModifier(FloatModifiable.ModifierType.OVERRIDING, "Enduring Defense", master2SeismicWaveEnergyCost.getCalculatedValue()));
            }
            for (GroundSlamDefender ability : wp.getAbilitiesMatching(GroundSlamDefender.class)) {
                modifiers.add(ability.getCooldown().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Enduring Defense", 1 - master2AbilityCooldownReductionPercent.getCalculatedValue() / 100));
            }
        }
        RegularCooldown<LastStandData> lastStandCooldown = new RegularCooldown<>(
                name,
                "LAST",
                LastStandData.class,
                data,
                wp,
                CooldownTypes.ABILITY,

                cooldownManager -> {
                },
                cooldownManager -> {
                    ChallengeAchievements.checkForAchievement(wp, ChallengeAchievements.HARDENED_SCALES);
                    if (pveMasterUpgrade2) {
                        modifiers.forEach(FloatModifiable.FloatModifier::forceEnd);
                    }
                },
                selfTickDuration,
                Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                    if (pveMasterUpgrade && ticksLeft % 15 == 0) {
                        for (WarlordsEntity we : PlayerFilter.entitiesAround(wp, radius, radius, radius)
                                .aliveEnemiesOf(wp)
                                .closestFirst(wp)
                        ) {
                            if (we instanceof WarlordsNPC) {
                                ((WarlordsNPC) we).getMob().setTarget(wp);
                            }
                        }
                    }
                })
        );
        lastStandCooldown.addModifier(Modifier.MODIFY_INCOMING_DAMAGE_AFTER_INTERVENE, (event, currentDamageValue) -> {
            currentDamageValue.addModifier(
                    FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name,
                    convertToDivisionDecimal(selfDamageReductionPercent),
                    contribution -> data.addAmountPrevented(Math.abs(contribution))
            );

                }
        );
        if (pveMasterUpgrade) {
            wp.addKnockbackModifier(wp, name, -masterKnockbackReductionPercent.getCalculatedValue(), lastStandCooldown);
        }
        wp.getCooldownManager().addCooldown(lastStandCooldown);
        for (WarlordsEntity standTarget : PlayerFilter.entitiesAround(wp, radius, radius, radius).aliveTeammatesOf(wp).excluding(wp)) {
            stats.targetsLastStanded++;
            EffectUtils.playParticleLinkAnimation(wp.getLocation(), standTarget.getLocation(), Particle.HAPPY_VILLAGER);
            final float[] amountPrevented = {0};
            standTarget.getCooldownManager().addCooldown(new RegularCooldown<>(name,
                    "LAST",
                    LastStandData.class,
                    data,
                    wp,
                    CooldownTypes.ABILITY,
                    cooldownManager -> {
                    },
                    allyTickDuration
            ).addModifier(Modifier.MODIFY_INCOMING_DAMAGE_AFTER_INTERVENE, (event, currentDamageValue) -> {
                        currentDamageValue.addModifier(
                                FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name,
                                convertToDivisionDecimal(teammateDamageReductionPercent),
                                contribution -> {
                                    amountPrevented[0] = Math.abs(contribution);
                                    data.addAmountPrevented(Math.abs(contribution));
                                }
                        );
                    }
            ).addModifier(Modifier.ON_INCOMING_SHIELD_DAMAGE, (event, currentDamageValue, isCrit) -> {
                data.addAmountPrevented(amountPrevented[0]);
                        wp.addInstance(InstanceBuilder.healing()
                                                      .ability(LastStand.this)
                                                      .source(wp)
                                                      .value(amountPrevented[0])
                                                      .showAsCrit(isCrit)
                                                      .flags(InstanceFlags.LAST_STAND_FROM_SHIELD));
                    }
            ).addModifier(Modifier.ON_INCOMING_DAMAGE, (event, currentDamageValue, isCrit) -> {
                        wp.addInstance(InstanceBuilder.healing()
                                                      .ability(LastStand.this)
                                                      .source(wp)
                                                      .value(amountPrevented[0])
                                                      .showAsCrit(isCrit)
                        );
                    }
            ));
            wp.sendMessage(WarlordsEntity.GIVE_ARROW_GREEN.append(Component.text(" Your Last Stand is now protecting ", NamedTextColor.GRAY))
                                                          .append(Component.text(standTarget.getName(), NamedTextColor.YELLOW))
                                                          .append(Component.text("!", NamedTextColor.GRAY)));
            standTarget.sendMessage(WarlordsEntity.RECEIVE_ARROW_GREEN.append(Component.text(" " + wp.getName() + "'s ", NamedTextColor.GRAY))
                                                                      .append(Component.text("Last Stand", NamedTextColor.YELLOW))
                                                                      .append(Component.text(" is now protecting you for ", NamedTextColor.GRAY))
                                                                      .append(Component.text(format(allyTickDuration / 20f), NamedTextColor.GOLD))
                                                                      .append(Component.text(" seconds!", NamedTextColor.GRAY)));
        }
        playActivationParticles(wp, radius);
        return true;
    }

    @Override
    public List<Object> getDescriptionVariables() {
        return List.of(
                selfDamageReductionPercent,
                selfTickDuration,
                radius,
                teammateDamageReductionPercent,
                allyTickDuration
        );
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(
                masterStat("cooldown"),
                masterStat("selfDamageReduction"),
                masterStat("radius"),
                masterKnockbackReductionPercent
        );
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(
                master2Stat("cooldown"),
                master2Stat("teammateDamageReduction"),
                master2Stat("radius"),
                master2AbilityCooldownReductionPercent,
                master2SeismicWaveEnergyCost
        );
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new LastStandBranch(abilityTree, this);
    }

    @Override
    public void multiplyTickDuration(float multiplier) {
        this.selfTickDuration *= multiplier;
        this.allyTickDuration *= multiplier;
    }

    @Override
    public int getTickDuration() {
        return selfTickDuration;
    }

    @Override
    public void setTickDuration(int tickDuration) {
        this.selfTickDuration = tickDuration;
    }

    @Override
    public LastStandStats getAbilityStats() {
        return stats;
    }

    public int getSelfDamageReduction() {
        return selfDamageReductionPercent;
    }

    public void setSelfDamageReductionPercent(int selfDamageReductionPercent) {
        this.selfDamageReductionPercent = selfDamageReductionPercent;
    }

    public int getTeammateDamageReduction() {
        return teammateDamageReductionPercent;
    }

    public void setTeammateDamageReductionPercent(int teammateDamageReductionPercent) {
        this.teammateDamageReductionPercent = teammateDamageReductionPercent;
    }

    public int getRadius() {
        return radius;
    }

    public void setRadius(int radius) {
        this.radius = radius;
    }

    public FloatModifiable getMasterKnockbackReductionPercent() {
        return masterKnockbackReductionPercent;
    }

    public FloatModifiable getMaster2AbilityCooldownReductionPercent() {
        return master2AbilityCooldownReductionPercent;
    }

    public FloatModifiable getMaster2SeismicWaveEnergyCost() {
        return master2SeismicWaveEnergyCost;
    }

    public static class LastStandData {

        private float amountPrevented = 0;

        public void addAmountPrevented(float amountPrevented) {
            this.amountPrevented += amountPrevented;
        }

        public float getAmountPrevented() {
            return amountPrevented;
        }

    }

    public static class LastStandStats extends AbstractAbilityStats<LastStand, LastStandStats> {

        @Field("targets_last_standed")
        private int targetsLastStanded = 0;

        @Override
        public Class<LastStandStats> getClazz() {
            return LastStandStats.class;
        }

        @Override
        public List<AbilityStatDisplay> getStatsDisplay() {
            List<AbilityStatDisplay> statsDisplay = new ArrayList<>(super.getStatsDisplay());
            statsDisplay.add(new AbilityStatDisplay("Targets Last Standed", targetsLastStanded));
            return statsDisplay;
        }

        @Override
        public LastStandStats merge(LastStandStats other, int multiplier) {
            LastStandStats stats = super.merge(other, multiplier);
            stats.targetsLastStanded = this.targetsLastStanded + other.targetsLastStanded * multiplier;
            return stats;
        }

        @Override
        public LastStandStats create() {
            return new LastStandStats();
        }

    }

}
