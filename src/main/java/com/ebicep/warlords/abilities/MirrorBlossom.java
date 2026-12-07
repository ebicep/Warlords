package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.AbstractAbility;
import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.abilities.internal.Damages;
import com.ebicep.warlords.abilities.internal.Duration;
import com.ebicep.warlords.abilities.internal.HitBox;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.abilities.internal.icon.BlueAbilityIcon;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.player.ingame.instances.InstanceFlags;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.mobs.bosses.bossabilities.OrbitingItemManager;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.rogue.assassin.MirrorBlossomBranch;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.*;
import org.bukkit.util.Vector;

import javax.annotation.Nonnull;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

public class MirrorBlossom extends AbstractAbility implements BlueAbilityIcon, HitBox, Duration, Damages<MirrorBlossom.DamageValues> {

    private final DamageValues damageValues = new DamageValues();
    private FloatModifiable radius;
    private int tickDuration;
    private int pulseIntervalTicks;
    private int slowness;
    private int critMultiplierIncrease;
    private FloatModifiable masterTickSpeedMultiplier;
    private FloatModifiable masterDamagePerHitPercent;
    private FloatModifiable masterMaxDamagePercent;
    private FloatModifiable master2SpeedPercent;
    private Value.RangedValue master2ExplosionDamage;

    public MirrorBlossom() {
        super(AbstractAbilityBuilder.create("mirrorBlossom").pvp());
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.radius = new FloatModifiable(ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("radius"), float.class));
        this.tickDuration = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("tickDuration"), int.class);
        this.pulseIntervalTicks = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("pulseIntervalTicks"), int.class);
        this.slowness = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("slowness"), int.class);
        this.critMultiplierIncrease = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("critMultiplierIncrease"), int.class);
        this.masterTickSpeedMultiplier = loadUpgradeValue("master.tickSpeedMultiplier");
        this.masterDamagePerHitPercent = loadUpgradeValue("master.damagePerHitPercent");
        this.masterMaxDamagePercent = loadUpgradeValue("master.maxDamagePercent");
        this.master2SpeedPercent = loadUpgradeValue("master2.speedPercent");
        this.master2ExplosionDamage = loadUpgradeRange("master2.explosionDamage");
    }

    @Override
    protected boolean onActivateInternal(@Nonnull WarlordsEntity wp) {

        Location groundLocation = wp.getLocation().clone();
        float hitbox = radius.getCalculatedValue();
        EffectUtils.playHelixAnimation(wp.getLocation(), hitbox, Particle.WARPED_SPORE, 2, 20);
        Utils.playGlobalSound(wp.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 2, 0.7f);
        Utils.playGlobalSound(groundLocation, Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 1, 0.5f);
        AtomicInteger stacks = new AtomicInteger(0);
        wp.getCooldownManager().addCooldown(new RegularCooldown<>(
                name,
                "BLOSSOM",
                MirrorBlossom.class,
                null,
                wp,
                CooldownTypes.ABILITY,
                cm -> {
                    if (!pveMasterUpgrade2) {
                        return;
                    }
                    Utils.playGlobalSound(groundLocation, Sound.ENTITY_DRAGON_FIREBALL_EXPLODE, 2, 0.5f);
                    EffectUtils.playBlossomAnimation(groundLocation, hitbox * 2, Particle.FLAME, 0);
                    EffectUtils.playFirework(groundLocation, FireworkEffect.builder()
                            .with(FireworkEffect.Type.BALL_LARGE)
                            .withColor(Color.SILVER)
                            .withTrail()
                            .build()
                    );
                    PlayerFilter.entitiesAround(groundLocation, hitbox, hitbox, hitbox)
                            .aliveEnemiesOf(wp)
                            .forEach(enemy -> {
                                enemy.addInstance(InstanceBuilder
                                        .damage()
                                        .cause("Mirror Blossom")
                                        .source(wp)
                                        .min(master2ExplosionDamage.getMinValue())
                                        .max(master2ExplosionDamage.getMaxValue())
                                        .flags(InstanceFlags.PIERCE)
                                );
                            });
                },
                tickDuration,
                Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                    if (ticksElapsed % (pveMasterUpgrade ? Math.max(1, (int) (pulseIntervalTicks / masterTickSpeedMultiplier.getCalculatedValue())) : pulseIntervalTicks) == 0) {
                        Utils.playGlobalSound(groundLocation, "notreadyalert", 2, 0.5f);
                        EffectUtils.playBlossomAnimation(groundLocation, hitbox, Particle.CHERRY_LEAVES, ticksElapsed);
                        PlayerFilter.entitiesAround(groundLocation, hitbox, hitbox, hitbox)
                                .aliveEnemiesOf(wp)
                                .forEach(enemy -> {
                                    enemy.addInstance(InstanceBuilder
                                            .damage()
                                            .cause("Mirror Blossom")
                                            .source(wp)
                                            .value(damageValues.blossomDamage)
                                    );
                                    enemy.addSpeedModifier(wp, getName(), -slowness, 20 * 2);

                                    enemy.getCooldownManager().limitCooldowns(RegularCooldown.class, MirrorBlossomData.class, 1);
                                    enemy.getCooldownManager().addCooldown(new RegularCooldown<>(
                                            name + " Debuff",
                                            null,
                                            MirrorBlossomData.class,
                                            null,
                                            wp,
                                            CooldownTypes.LOW_LEVEL_DEBUFF,
                                            cm -> {},
                                            10 * 20
                                    ).addModifier(Modifier.ON_INCOMING_DAMAGE, (event, currentDamageValue, isCrit) -> {
                                        if (event.getCause().contains("Mirror")) {
                                            stacks.getAndIncrement();
                                        }
                                    }).addModifier(Modifier.MODIFY_INCOMING_DAMAGE_AFTER_INTERVENE, (event, currentDamageValue) -> {
                                        if (!pveMasterUpgrade) {
                                            return;
                                        }
                                        if (event.getCause().contains("Judgement")) {
                                            float multiplier = 1 + Math.min(masterMaxDamagePercent.getCalculatedValue(), stacks.get() * masterDamagePerHitPercent.getCalculatedValue()) / 100;
                                            currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name, multiplier);
                                        }
                                    }));
                                });
                    }

                })
        ).addModifier(Modifier.MODIFY_OUTGOING_CRIT_MULTIPLIER, (event, currentCritMultiplier) -> {
            currentCritMultiplier.addModifier(FloatModifiable.ModifierType.ADDITIVE, name, critMultiplierIncrease);
        }));

        // flying swords
        addSecondaryAbility(10, () -> {
            wp.setVelocity(name, new Vector(0, 1, 0), true);
            wp.getCooldownManager().removeStrongDebuffCooldowns();
            wp.getCooldownManager().removeDebuffCooldowns();
            Utils.playGlobalSound(wp.getLocation(), "warrior.revenant.orbsoflife", 2, 1.9f);
            var orbit = new OrbitingItemManager(
                    wp::getLocation,
                    hitbox,
                    1.5,
                    12,
                    1.5f,
                    wp,
                    Objects.requireNonNull(wp.getWeaponItem()).getType()
            );
            orbit.spawnItems(12);
            orbit.start();

            PlayerFilter.entitiesAround(groundLocation, hitbox, hitbox, hitbox)
                    .aliveEnemiesOf(wp)
                    .forEach(enemy -> {
                        enemy.addInstance(InstanceBuilder
                                .damage()
                                .cause("Mirror Blossom")
                                .source(wp)
                                .value(damageValues.recastDamage)
                        );
                    });
            new GameRunnable(wp.getGame()) {
                @Override
                public void run() {
                    orbit.stop();
                }
            }.runTaskLater(15);
        }, false, secondaryAbility -> !wp.getCooldownManager().hasCooldown(MirrorBlossom.class));

        return true;
    }

    public static class MirrorBlossomData {

    }

    @Override
    public DamageValues getDamageValues() {
        return damageValues;
    }

    public static class DamageValues implements Value.ValueHolder {

        private Value.RangedValueCritable blossomDamage = new Value.RangedValueCritable(127, 163, 20, 175);
        private Value.RangedValueCritable recastDamage = new Value.RangedValueCritable(809, 1205, 20, 175);
        private List<Value> values = List.of(blossomDamage, recastDamage);

        @Override
        public List<Value> getValues() {
            return values;
        }

        @Override
        public void init(AbstractAbilityBuilder builder) {
            this.blossomDamage = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldNameDamage("blossomDamage"), Value.RangedValueCritable.class);
            this.recastDamage = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldNameDamage("recastDamage"), Value.RangedValueCritable.class);
            this.values = List.of(blossomDamage, recastDamage);
        }

    }

    @Override
    public FloatModifiable getHitBoxRadius() {
        return radius;
    }

    @Override
    public List<Object> getDescriptionVariables() {
        return List.of(tickDuration, damageValues.blossomDamage, pulseIntervalTicks, radius, slowness, critMultiplierIncrease, damageValues.recastDamage);
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(masterStat("duration"), masterTickSpeedMultiplier, masterDamagePerHitPercent, masterMaxDamagePercent);
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2SpeedPercent, master2ExplosionDamage);
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new MirrorBlossomBranch(abilityTree, this);
    }

    @Override
    public int getTickDuration() {
        return tickDuration;
    }

    @Override
    public void setTickDuration(int tickDuration) {
        this.tickDuration = tickDuration;
    }

    public FloatModifiable getMasterTickSpeedMultiplier() {
        return masterTickSpeedMultiplier;
    }

    public FloatModifiable getMasterDamagePerHitPercent() {
        return masterDamagePerHitPercent;
    }

    public FloatModifiable getMasterMaxDamagePercent() {
        return masterMaxDamagePercent;
    }

    public FloatModifiable getMaster2SpeedPercent() {
        return master2SpeedPercent;
    }

    public Value.RangedValue getMaster2ExplosionDamage() {
        return master2ExplosionDamage;
    }
}
