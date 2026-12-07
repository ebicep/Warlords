package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.*;
import com.ebicep.warlords.abilities.internal.icon.OrangeAbilityIcon;
import com.ebicep.warlords.achievements.types.ChallengeAchievements;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceFlags;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.paladin.crusader.InspiringPresenceBranch;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.springframework.data.mongodb.core.mapping.Field;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class InspiringPresence extends AbstractAbility implements OrangeAbilityIcon, Duration, HitBox, CanReduceCooldowns, AbilityStats<InspiringPresence, InspiringPresence.InspiringPresenceStats> {

    private final InspiringPresenceStats stats = new InspiringPresenceStats();
    private int speedBuff = 30;
    private FloatModifiable radius = new FloatModifiable(10);
    private int tickDuration = 240;
    private int energyPerSecond = 10;
    private FloatModifiable masterCooldownReductionSeconds;
    private FloatModifiable masterAllyCooldownReductionPercent;
    private FloatModifiable master2EnergyPerHit;
    private FloatModifiable master2EnergyPerReflectedHit;

    public InspiringPresence() {
        super(AbstractAbilityBuilder.create("inspiringPresence").pvp());
    }

    public InspiringPresence(AbstractAbilityBuilder builder) {
        super(builder);
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.speedBuff = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("speedBuff"), int.class);
        this.radius = new FloatModifiable(ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("radius"), float.class));
        this.tickDuration = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("tickDuration"), int.class);
        this.energyPerSecond = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("energyPerSecond"), int.class);
        this.masterCooldownReductionSeconds = loadUpgradeValue("master.cooldownReductionSeconds");
        this.masterAllyCooldownReductionPercent = loadUpgradeValue("master.allyCooldownReductionPercent");
        this.master2EnergyPerHit = loadUpgradeValue("master2.energyPerHit");
        this.master2EnergyPerReflectedHit = loadUpgradeValue("master2.energyPerReflectedHit");
    }

    @Override
    protected boolean onActivateInternal(@Nonnull WarlordsEntity wp) {
        Utils.playGlobalSound(wp.getLocation(), "paladin.inspiringpresence.activation", 2, 1);
        wp.addSpeedModifier(wp, name, speedBuff, tickDuration);
        String uuid = " " + Integer.toHexString((int) (System.nanoTime() ^ wp.hashCode()));
        float rad = radius.getCalculatedValue();
        List<WarlordsEntity> teammatesNear = PlayerFilter.entitiesAround(wp, rad, rad, rad).aliveTeammatesOfExcludingSelf(wp).toList();
        InspiringPresenceData data = new InspiringPresenceData();
        data.setAlliesHitCount(teammatesNear.size());
        RegularCooldown<InspiringPresenceData> presenceCooldown = new RegularCooldown<>(
                name + uuid,
                "PRES",
                InspiringPresenceData.class,
                data,
                wp,
                CooldownTypes.ABILITY,
                cooldownManager -> {
                },
                cooldownManager -> {
                    wp.getSpeed().removeModifier(name);
                    ChallengeAchievements.checkForAchievement(wp, ChallengeAchievements.PORTABLE_ENERGIZER);
                },
                tickDuration,
                Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                    if (ticksElapsed % 4 == 0) {
                        Location location = wp.getLocation();
                        location.add(0, 1.5, 0);
                        EffectUtils.displayParticle(Particle.SMOKE, location, 1, 0.3, 0.3, 0.3, 0.02);
                        EffectUtils.displayParticle(Particle.EFFECT, location, 2, 0.3, 0.3, 0.3, 0.5);
                    }
                })
        );
        presenceCooldown.addModifier(Modifier.ON_INCOMING_DAMAGE, (event, currentDamageValue, isCrit) -> {
                    if (pveMasterUpgrade2) {
                        boolean isReflectionDamage = event.getFlags().add(InstanceFlags.REFLECTIVE_DAMAGE);
                        int energyAmount = isReflectionDamage ? master2EnergyPerHit.getRoundedValue() : master2EnergyPerReflectedHit.getRoundedValue();
                        wp.addEnergy(wp, "Resilient Presence", energyAmount);
                        teammatesNear.forEach(teammate -> teammate.addEnergy(teammate, "Resilient Presence", energyAmount));
                    }
                }
        );
        presenceCooldown.addModifier(Modifier.ENERGY_GAIN_PER_TICK, energyGainPerTick -> {
                    float energy = energyPerSecond / 20f;
                    data.addEnergyGivenFromStrikeAndPresence(energy);
            energyGainPerTick.addModifier(FloatModifiable.ModifierType.ADDITIVE, name + uuid, energy);
                }
        );
        wp.getCooldownManager().addCooldown(presenceCooldown);
        if (pveMasterUpgrade) {
            resetCooldowns(wp);
        }
        for (WarlordsEntity presenceTarget : teammatesNear) {
            stats.targetsHit++;
            data.getPlayersAffected().add(presenceTarget);
            if (pveMasterUpgrade) {
                resetCooldowns(presenceTarget);
            }
            wp.sendMessage(WarlordsEntity.GIVE_ARROW_GREEN.append(Component.text(" Your ", NamedTextColor.GRAY))
                                                          .append(Component.text(name, NamedTextColor.YELLOW))
                                                          .append(Component.text(" inspired " + presenceTarget.getName() + "!", NamedTextColor.GRAY)));
            presenceTarget.sendMessage(WarlordsEntity.RECEIVE_ARROW_GREEN.append(Component.text(" " + wp.getName() + "'s ", NamedTextColor.GRAY))
                                                                         .append(Component.text(name, NamedTextColor.YELLOW))
                                                                         .append(Component.text(" inspired you!", NamedTextColor.GRAY)));
            presenceTarget.addSpeedModifier(wp, name, speedBuff, tickDuration);
            List<FloatModifiable.FloatModifier> modifiers;
            if (pveMasterUpgrade) {
                modifiers = presenceTarget.getAbilities().stream().map(ability -> ability.getCooldown().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER,
                        name + " Master", 1 - masterAllyCooldownReductionPercent.getCalculatedValue() / 100
                )).toList();
            } else {
                modifiers = Collections.emptyList();
            }
            presenceTarget.getCooldownManager().addCooldown(new RegularCooldown<>(
                    name,
                    "PRES",
                    InspiringPresenceData.class,
                    data,
                    wp,
                    CooldownTypes.ABILITY,
                    cooldownManager -> {
                    },
                    cooldownManager -> {
                        presenceTarget.getSpeed().removeModifier(name);
                        modifiers.forEach(FloatModifiable.FloatModifier::forceEnd);
                    },
                    tickDuration,
                    Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                    })
            ).addModifier(Modifier.ENERGY_GAIN_PER_TICK, energyGainPerTick -> {
                        float energy = energyPerSecond / 20f;
                        data.addEnergyGivenFromStrikeAndPresence(energy);
                energyGainPerTick.addModifier(FloatModifiable.ModifierType.ADDITIVE, name + uuid, energy);
                    }
            ));
        }
        return true;
    }

    @Override
    public List<Object> getDescriptionVariables() {
        return List.of(radius, energyPerSecond, speedBuff, tickDuration);
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(masterStat("cooldown"), masterCooldownReductionSeconds, masterAllyCooldownReductionPercent);
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(
                master2Stat("cooldown"),
                master2Stat("speedBuff"),
                master2Stat("passiveDamageReduction"),
                master2EnergyPerHit
        );
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new InspiringPresenceBranch(abilityTree, this);
    }

    private void resetCooldowns(WarlordsEntity we) {
        for (AbstractAbility ability : we.getAbilities()) {
            ability.subtractCurrentCooldown(masterCooldownReductionSeconds.getCalculatedValue());
        }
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
    public FloatModifiable getHitBoxRadius() {
        return radius;
    }

    @Override
    public InspiringPresenceStats getAbilityStats() {
        return stats;
    }

    public int getEnergyPerSecond() {
        return energyPerSecond;
    }

    public void setEnergyPerSecond(int energyPerSecond) {
        this.energyPerSecond = energyPerSecond;
    }

    public int getSpeedBuff() {
        return speedBuff;
    }

    public void setSpeedBuff(int speedBuff) {
        this.speedBuff = speedBuff;
    }

    public FloatModifiable getMasterCooldownReductionSeconds() {
        return masterCooldownReductionSeconds;
    }

    public FloatModifiable getMasterAllyCooldownReductionPercent() {
        return masterAllyCooldownReductionPercent;
    }

    public FloatModifiable getMaster2EnergyPerHit() {
        return master2EnergyPerHit;
    }

    public FloatModifiable getMaster2EnergyPerReflectedHit() {
        return master2EnergyPerReflectedHit;
    }

    public static class InspiringPresenceData {

        private final List<WarlordsEntity> playersAffected = new ArrayList<>();

        private int alliesHitCount;

        private double energyGivenFromStrikeAndPresence = 0;

        public void addEnergyGivenFromStrikeAndPresence(double energyGivenFromStrikeAndPresence) {
            this.energyGivenFromStrikeAndPresence += energyGivenFromStrikeAndPresence;
        }

        public List<WarlordsEntity> getPlayersAffected() {
            return playersAffected;
        }

        public int getAlliesHitCount() {
            return alliesHitCount;
        }

        public void setAlliesHitCount(int alliesHitCount) {
            this.alliesHitCount = alliesHitCount;
        }

        public double getEnergyGivenFromStrikeAndPresence() {
            return energyGivenFromStrikeAndPresence;
        }

    }

    public static class InspiringPresenceStats extends AbstractAbilityStats<InspiringPresence, InspiringPresenceStats> {

        @Field("targets_hit")
        private int targetsHit = 0;

        @Override
        public Class<InspiringPresenceStats> getClazz() {
            return InspiringPresenceStats.class;
        }

        @Override
        public List<AbilityStatDisplay> getStatsDisplay() {
            List<AbilityStatDisplay> statsDisplay = new ArrayList<>(super.getStatsDisplay());
            statsDisplay.add(new AbilityStatDisplay("Targets Hit", targetsHit));
            return statsDisplay;
        }

        @Override
        public InspiringPresenceStats merge(InspiringPresenceStats other, int multiplier) {
            InspiringPresenceStats stats = super.merge(other, multiplier);
            stats.targetsHit = this.targetsHit + other.targetsHit * multiplier;
            return stats;
        }

        @Override
        public InspiringPresenceStats create() {
            return new InspiringPresenceStats();
        }

    }

}
