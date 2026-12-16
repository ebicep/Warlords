package com.ebicep.warlords.pve.mobs;

import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.abilities.internal.DamageCheck;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.events.player.ingame.WarlordsDamageHealingEvent;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsNPC;
import com.ebicep.warlords.player.ingame.cooldowns.AbstractCooldown;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownFilter;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownUtils;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.player.ingame.instances.InstanceFlags;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.player.ingame.motionsystem.KnockbackImmunity;
import com.ebicep.warlords.player.ingame.motionsystem.MotionModifier;
import com.ebicep.warlords.player.ingame.motionsystem.MotionModifierBuilder;
import com.ebicep.warlords.util.java.Pair;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

public enum Aspect {

    ARMOURED("Armoured", TextColor.color(161, 161, 161)) {
        private static final float NO_RESISTANCE_BONUS = 20;
        private static final float SPEED_REDUCTION = -25;
        private static final float STEAL_AMOUNT = 3;
        private static final float MAX_STOLEN = 30;
        private static final int STEAL_DURATION = 100;

        @Override
        public void apply(WarlordsEntity warlordsEntity) {
            // passive damage reduction is doubled, or set to 20% if the mob has none
            float baseResistance = warlordsEntity.getSpec().getDamageResistance();
            float resistanceBonus = baseResistance > 0 ? baseResistance : NO_RESISTANCE_BONUS;
            warlordsEntity.setDamageResistance(warlordsEntity.getSpec().getDamageResistance() + resistanceBonus);
            AtomicBoolean hasResistance = new AtomicBoolean(true);

            // applied directly to the motion system so the debuff immunity below does not cancel it
            MotionModifier speedModifier = new MotionModifierBuilder().setFrom(warlordsEntity)
                                                                      .setName("Aspect - Armoured")
                                                                      .setModifier(SPEED_REDUCTION)
                                                                      .setDuration(-1)
                                                                      .build();
            warlordsEntity.getSpeed().addModifier(speedModifier);

            List<RegularCooldown<?>> activeSteals = new ArrayList<>();
            warlordsEntity.getCooldownManager().addCooldown(new PermanentCooldown<>(
                    "Aspect - Armoured",
                    null,
                    Aspect.class,
                    null,
                    warlordsEntity,
                    CooldownTypes.ASPECT,
                    cooldownManager -> {
                    },
                    false,
                    (cooldown, ticksElapsed) -> {
                        boolean negated = Aspect.isNegated(warlordsEntity);
                        if (negated && hasResistance.get()) {
                            hasResistance.set(false);
                            warlordsEntity.setDamageResistance(warlordsEntity.getSpec().getDamageResistance() - resistanceBonus);
                            speedModifier.setModifier(0);
                        } else if (!negated && !hasResistance.get()) {
                            hasResistance.set(true);
                            warlordsEntity.setDamageResistance(warlordsEntity.getSpec().getDamageResistance() + resistanceBonus);
                            speedModifier.setModifier(SPEED_REDUCTION);
                        }
                        if (!negated) {
                            playAura(warlordsEntity, ARMOURED, ticksElapsed, Particle.ASH);
                        }
                        if (ticksElapsed % 20 == 0) {
                            EffectUtils.playCircularShieldAnimationWithInnerCircle(
                                    warlordsEntity.getLocation(),
                                    Particle.ASH,
                                    Particle.CRIMSON_SPORE,
                                    1, 1,
                                    3,
                                    1
                            );
                        }
                    }
            ) {
                @Override
                protected Listener getListener() {
                    return CooldownUtils.getDebuffImmunityListener(CooldownUtils.DebuffImmunity
                            .create(warlordsEntity)
                            .cooldownPredicate(event -> !Aspect.isNegated(warlordsEntity) && CooldownUtils.DebuffImmunity.DEFAULT_COOLDOWN.test(event))
                            .speedPredicate(event -> !Aspect.isNegated(warlordsEntity) && CooldownUtils.DebuffImmunity.DEFAULT_SPEED.test(event))
                            .potionPredicate(event -> !Aspect.isNegated(warlordsEntity) && CooldownUtils.DebuffImmunity.DEFAULT_POTION.test(event))
                    );
                }
            }.addModifier(Modifier.ON_OUTGOING_DAMAGE, (event, currentDamageValue, isCrit) -> {
                        if (Aspect.isNegated(warlordsEntity)) {
                            return;
                        }
                        if (isProc(event)) {
                            return;
                        }
                        activeSteals.removeIf(regularCooldown -> regularCooldown.getTicksLeft() <= 0);
                        if (activeSteals.size() * STEAL_AMOUNT >= MAX_STOLEN) {
                            return;
                        }
                        WarlordsEntity receiver = event.getWarlordsEntity();
                        if (receiver == warlordsEntity) {
                            return;
                        }
                        // steal from the target
                        float stolen = Math.min(STEAL_AMOUNT, receiver.getSpec().getDamageResistance());
                        receiver.setDamageResistance(receiver.getSpec().getDamageResistance() - stolen);
                        AtomicBoolean restoredReceiver = new AtomicBoolean(false);
                        receiver.getCooldownManager().addCooldown(new RegularCooldown<>(
                                "Aspect - Armoured Sunder",
                                "SUNDER",
                                Aspect.class,
                                null,
                                warlordsEntity,
                                CooldownTypes.ASPECT,
                                cooldownManager -> {
                                    if (!restoredReceiver.getAndSet(true)) {
                                        receiver.setDamageResistance(receiver.getSpec().getDamageResistance() + stolen);
                                    }
                                },
                                cooldownManager -> {
                                    if (!restoredReceiver.getAndSet(true)) {
                                        receiver.setDamageResistance(receiver.getSpec().getDamageResistance() + stolen);
                                    }
                                },
                                STEAL_DURATION
                        ));
                        // and give it to the mob
                        warlordsEntity.setDamageResistance(warlordsEntity.getSpec().getDamageResistance() + STEAL_AMOUNT);
                        AtomicBoolean restoredSelf = new AtomicBoolean(false);
                        RegularCooldown<?> stealCooldown = new RegularCooldown<>(
                                "Aspect - Armoured Steal",
                                null,
                                Aspect.class,
                                null,
                                warlordsEntity,
                                CooldownTypes.ASPECT,
                                cooldownManager -> {
                                    if (!restoredSelf.getAndSet(true)) {
                                        warlordsEntity.setDamageResistance(warlordsEntity.getSpec().getDamageResistance() - STEAL_AMOUNT);
                                    }
                                },
                                cooldownManager -> {
                                    if (!restoredSelf.getAndSet(true)) {
                                        warlordsEntity.setDamageResistance(warlordsEntity.getSpec().getDamageResistance() - STEAL_AMOUNT);
                                    }
                                },
                                STEAL_DURATION
                        );
                        activeSteals.add(stealCooldown);
                        warlordsEntity.getCooldownManager().addCooldown(stealCooldown);
                    }
            ));
        }
    },
    CHILLING("Chilling", TextColor.color(68, 204, 204)) {
        private static final double AURA_RADIUS = 6;
        private static final float AURA_SLOW = -30;
        private static final float AURA_DAMAGE_TAKEN = 1.1f;
        private static final int AURA_REFRESH_TICKS = 15;
        private static final float HIT_SLOW = -40;
        private static final int HIT_SLOW_DURATION = 40;
        private static final int HITS_TO_FREEZE = 3;
        private static final int FREEZE_DURATION = 60;

        @Override
        public void apply(WarlordsEntity warlordsEntity) {
            Map<WarlordsEntity, Integer> hitCounts = new HashMap<>();
            warlordsEntity.getCooldownManager().addCooldown(new PermanentCooldown<>(
                    "Aspect - Chilling",
                    null,
                    Aspect.class,
                    null,
                    warlordsEntity,
                    CooldownTypes.ASPECT,
                    cooldownManager -> {
                    },
                    false,
                    (cooldown, ticksElapsed) -> {
                        if (Aspect.isNegated(warlordsEntity)) {
                            return;
                        }
                        playAura(warlordsEntity, CHILLING, ticksElapsed, Particle.SNOWFLAKE);
                        if (ticksElapsed % 10 != 0) {
                            return;
                        }
                        EffectUtils.playCrownAnimation(warlordsEntity.getLocation(), Particle.SNOWFLAKE);
                        playRing(warlordsEntity.getLocation(), AURA_RADIUS, Particle.SNOWFLAKE, 24);
                        PlayerFilter.entitiesAround(warlordsEntity, AURA_RADIUS, AURA_RADIUS, AURA_RADIUS)
                                    .aliveEnemiesOf(warlordsEntity)
                                    .forEach(enemy -> {
                                        enemy.addSpeedModifier(warlordsEntity, "Aspect - Chilling Aura", AURA_SLOW, AURA_REFRESH_TICKS);
                                        refreshOrAdd(enemy, "Aspect - Chilling Aura", AURA_REFRESH_TICKS, () -> new RegularCooldown<>(
                                                "Aspect - Chilling Aura",
                                                "CHILL",
                                                Aspect.class,
                                                null,
                                                warlordsEntity,
                                                CooldownTypes.ASPECT,
                                                cooldownManager -> {
                                                },
                                                AURA_REFRESH_TICKS
                                        ).addModifier(Modifier.INCOMING_DAMAGE_BEFORE_INTERVENE, (event, currentDamageValue) -> {
                                                    currentDamageValue.addModifier(
                                                            FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER,
                                                            "Aspect - Chilling Aura",
                                                            AURA_DAMAGE_TAKEN
                                                    );
                                                }
                                        ));
                                    });
                    }
            ).addModifier(Modifier.ON_OUTGOING_DAMAGE, (event, currentDamageValue, isCrit) -> {
                        if (Aspect.isNegated(warlordsEntity)) {
                            return;
                        }
                        if (isProc(event)) {
                            return;
                        }
                        WarlordsEntity receiver = event.getWarlordsEntity();
                        if (receiver == warlordsEntity) {
                            return;
                        }
                        receiver.addSpeedModifier(warlordsEntity, "Aspect - Chilling", HIT_SLOW, HIT_SLOW_DURATION);
                        hitCounts.keySet().removeIf(WarlordsEntity::isDead);
                        int hits = hitCounts.merge(receiver, 1, Integer::sum);
                        if (hits >= HITS_TO_FREEZE) {
                            hitCounts.remove(receiver);
                            if (receiver.setStunTicks(FREEZE_DURATION)) {
                                EffectUtils.displayParticle(Particle.SNOWFLAKE, receiver.getLocation().add(0, 1, 0), 30, .4, .8, .4, 0);
                                Utils.playGlobalSound(receiver.getLocation(), Sound.BLOCK_GLASS_BREAK, 1, 0.6f);
                                receiver.sendMessage(Component.text("You have been frozen by ", NamedTextColor.GRAY)
                                                              .append(warlordsEntity.getColoredName())
                                                              .append(Component.text("!", NamedTextColor.GRAY)));
                            }
                        }
                    }
            ));
        }
    },
    EVASIVE("Evasive", TextColor.color(242, 242, 242)) {
        @Override
        public void apply(WarlordsEntity warlordsEntity) {
            warlordsEntity.getCooldownManager().addCooldown(new PermanentCooldown<>(
                    "Aspect - Evasive",
                    null,
                    Aspect.class,
                    null,
                    warlordsEntity,
                    CooldownTypes.ASPECT,
                    cooldownManager -> {
                    },
                    false,
                    (cooldown, ticksElapsed) -> {
                        if (!Aspect.isNegated(warlordsEntity)) {
                            playAura(warlordsEntity, EVASIVE, ticksElapsed, Particle.WHITE_ASH);
                        }
                    }
            ) {

                @Override
                protected Listener getListener() {
                    return getDodgeListener(warlordsEntity, .05);
                }
            });
        }
    },
    INFERNAL("Infernal", TextColor.color(255, 121, 121)) {
        private static final int BURN_DURATION = 100;
        private static final int TRAIL_DURATION = 60;
        private static final double TRAIL_RADIUS = 1.25;
        private static final int WAVE_INTERVAL = 200;
        private static final double WAVE_RADIUS = 6;
        private static final float WAVE_DAMAGE_PERCENT = 0.15f;

        @Override
        public void apply(WarlordsEntity warlordsEntity) {
            // location -> tick the trail point expires
            LinkedList<Pair<Location, Integer>> trail = new LinkedList<>();
            warlordsEntity.getCooldownManager().addCooldown(new PermanentCooldown<>(
                    "Aspect - Infernal",
                    null,
                    Aspect.class,
                    null,
                    warlordsEntity,
                    CooldownTypes.ASPECT,
                    cooldownManager -> {
                    },
                    false,
                    (cooldown, ticksElapsed) -> {
                        trail.removeIf(point -> point.getB() <= ticksElapsed);
                        if (Aspect.isNegated(warlordsEntity)) {
                            return;
                        }
                        playAura(warlordsEntity, INFERNAL, ticksElapsed, Particle.SMALL_FLAME);
                        // fire trail
                        if (ticksElapsed % 5 == 0) {
                            Location location = warlordsEntity.getLocation();
                            if (trail.isEmpty() || trail.getLast().getA().distanceSquared(location) > .5 * .5) {
                                trail.add(new Pair<>(location, ticksElapsed + TRAIL_DURATION));
                            }
                        }
                        if (ticksElapsed % 10 == 0 && !trail.isEmpty()) {
                            for (Pair<Location, Integer> point : trail) {
                                EffectUtils.displayParticle(Particle.FLAME, point.getA().clone().add(0, .1, 0), 2, .3, 0, .3, 0);
                            }
                            PlayerFilter.playingGame(warlordsEntity.getGame())
                                        .aliveEnemiesOf(warlordsEntity)
                                        .filter(enemy -> {
                                            Location enemyLocation = enemy.getLocation();
                                            for (Pair<Location, Integer> point : trail) {
                                                Location trailLocation = point.getA();
                                                if (trailLocation.getWorld() == enemyLocation.getWorld() &&
                                                        trailLocation.distanceSquared(enemyLocation) <= TRAIL_RADIUS * TRAIL_RADIUS
                                                ) {
                                                    return true;
                                                }
                                            }
                                            return false;
                                        })
                                        .forEach(enemy -> giveBurn(warlordsEntity, enemy));
                        }
                        // fire wave
                        if (ticksElapsed > 0 && ticksElapsed % WAVE_INTERVAL == 0) {
                            Location location = warlordsEntity.getLocation();
                            Utils.playGlobalSound(location, Sound.ENTITY_BLAZE_SHOOT, 2, 0.5f);
                            for (double radius = 1; radius <= WAVE_RADIUS; radius += 1) {
                                playRing(location, radius, Particle.FLAME, (int) (radius * 8));
                            }
                            PlayerFilter.entitiesAround(warlordsEntity, WAVE_RADIUS, WAVE_RADIUS, WAVE_RADIUS)
                                        .aliveEnemiesOf(warlordsEntity)
                                        .forEach(enemy -> {
                                            enemy.addInstance(InstanceBuilder
                                                    .damage()
                                                    .cause("Fire Wave")
                                                    .source(warlordsEntity)
                                                    .value(enemy.getMaxHealth() * WAVE_DAMAGE_PERCENT)
                                            );
                                        });
                        }
                    }
            ));
        }

        private void giveBurn(WarlordsEntity from, WarlordsEntity receiver) {
            Optional<RegularCooldown> existing = new CooldownFilter<>(receiver, RegularCooldown.class)
                    .filterCooldownName("Aspect - Burn")
                    .findAny();
            if (existing.isPresent()) {
                existing.get().setTicksLeft(Math.max(existing.get().getTicksLeft(), BURN_DURATION));
                return;
            }
            receiver.getCooldownManager().addCooldown(new RegularCooldown<>(
                    "Aspect - Burn",
                    "BRN",
                    Aspect.class,
                    null,
                    from,
                    CooldownTypes.LOW_LEVEL_DEBUFF,
                    cooldownManager -> {
                    },
                    BURN_DURATION,
                    Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                        if (ticksLeft % 20 == 0) {
                            if (Aspect.isNegated(from)) {
                                return;
                            }
                            float healthDamage = receiver.getMaxHealth() * 0.005f;
                            healthDamage = DamageCheck.clamp(healthDamage);
                            receiver.addInstance(InstanceBuilder
                                    .damage()
                                    .cause("Burn")
                                    .source(from)
                                    .value(healthDamage)
                                    .flags(InstanceFlags.RECURSIVE, InstanceFlags.DOT)
                            );
                        }
                    })
            ).addModifier(Modifier.INCOMING_DAMAGE_BEFORE_INTERVENE, (e, currentDamageValue) -> {
                        if (!Aspect.isNegated(from)) {
                            currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Aspect - Burn", 1.2f);
                        }
                    }
            ));
        }
    },
    JUGGERNAUT("Juggernaut", TextColor.color(255, 242, 0)) {
        @Override
        public void apply(WarlordsEntity warlordsEntity) {
            scaleEntity(warlordsEntity, 1.2);
            float additionalHealth = warlordsEntity.getMaxBaseHealth();
            AtomicReference<FloatModifiable.FloatModifier> modifier = new AtomicReference<>(warlordsEntity.getHealth().addModifier(FloatModifiable.ModifierType.ADDITIVE,
                    name + " (Base)", additionalHealth
            ));
            warlordsEntity.heal();
            AtomicReference<MotionModifier> knockbackImmunity = new AtomicReference<>(giveKnockbackImmunity(warlordsEntity));
            AtomicBoolean hasEffect = new AtomicBoolean(true);
            warlordsEntity.getCooldownManager().addCooldown(new PermanentCooldown<>(
                    "Aspect - Juggernaut",
                    null,
                    Aspect.class,
                    null,
                    warlordsEntity,
                    CooldownTypes.BUFF,
                    cooldownManager -> {
                    },
                    false,
                    (cooldown, ticksElapsed) -> {
                        if (Aspect.isNegated(warlordsEntity)) {
                            if (hasEffect.get()) {
                                hasEffect.set(false);
                                modifier.get().forceEnd();
                                knockbackImmunity.get().setTicksLeft(0);
                            }
                        } else if (!hasEffect.get()) {
                            hasEffect.set(true);
                            modifier.set(warlordsEntity.getHealth().addModifier(FloatModifiable.ModifierType.ADDITIVE, name + " (Base)", additionalHealth));
                            knockbackImmunity.set(giveKnockbackImmunity(warlordsEntity));
                        }
                        if (hasEffect.get()) {
                            playAura(warlordsEntity, JUGGERNAUT, ticksElapsed, Particle.CRIT, 1.6f);
                        }
                    }
            ));
        }

        private MotionModifier giveKnockbackImmunity(WarlordsEntity warlordsEntity) {
            MotionModifier knockbackImmunity = new MotionModifierBuilder()
                    .setFrom(warlordsEntity)
                    .setName("Aspect - Juggernaut")
                    .setModifier(KnockbackImmunity.MODIFIER)
                    .setDuration(-1)
                    .addAddons(new KnockbackImmunity())
                    .build();
            warlordsEntity.addKnockbackModifier(knockbackImmunity);
            return knockbackImmunity;
        }
    },
    REGENERATIVE("Regenerative", TextColor.color(121, 255, 121)) {
        @Override
        public void apply(WarlordsEntity warlordsEntity) {
            warlordsEntity.getCooldownManager().addCooldown(new PermanentCooldown<>(
                    "Aspect - Regenerative",
                    null,
                    Aspect.class,
                    null,
                    warlordsEntity,
                    CooldownTypes.BUFF,
                    cooldownManager -> {
                    },
                    false,
                    (cooldown, ticksElapsed) -> {
                        if (Aspect.isNegated(warlordsEntity)) {
                            return;
                        }
                        playAura(warlordsEntity, REGENERATIVE, ticksElapsed, Particle.HAPPY_VILLAGER);
                        if (ticksElapsed % 20 == 0) {
                            warlordsEntity.addInstance(InstanceBuilder
                                    .healing()
                                    .cause("Regenerative")
                                    .source(warlordsEntity)
                                    .value(300)
                            );
                        }
                    }
            ));
        }
    },
    SWIFT("Swift", TextColor.color(121, 121, 255)) {
        private static final float SPEED_BONUS = 50;
        private static final double AURA_RADIUS = 5;
        private static final float AURA_SPEED_BONUS = 20;
        private static final int AURA_REFRESH_TICKS = 15;

        @Override
        public void apply(WarlordsEntity warlordsEntity) {
            scaleEntity(warlordsEntity, 0.8);
            MotionModifier modifier = new MotionModifierBuilder().setFrom(warlordsEntity).setName("Aspect - Swift").setModifier(SPEED_BONUS).setDuration(-1).build();
            warlordsEntity.getSpeed().addModifier(modifier);
            warlordsEntity.getCooldownManager().addCooldown(new PermanentCooldown<>(
                    "Aspect - Swift",
                    null,
                    Aspect.class,
                    null,
                    warlordsEntity,
                    CooldownTypes.ASPECT,
                    cooldownManager -> {
                    },
                    false,
                    (cooldown, ticksElapsed) -> {
                        if (Aspect.isNegated(warlordsEntity)) {
                            modifier.setModifier(0);
                            return;
                        }
                        modifier.setModifier(SPEED_BONUS);
                        playAura(warlordsEntity, SWIFT, ticksElapsed, null);
                        if (ticksElapsed % 4 == 0) {
                            EffectUtils.displayParticle(Particle.CLOUD, warlordsEntity.getLocation().add(0, .1, 0), 1, .2, 0, .2, 0);
                        }
                        if (ticksElapsed % 10 == 0) {
                            PlayerFilter.entitiesAround(warlordsEntity, AURA_RADIUS, AURA_RADIUS, AURA_RADIUS)
                                        .aliveTeammatesOfExcludingSelf(warlordsEntity)
                                        .forEach(ally -> ally.addSpeedModifier(warlordsEntity, "Aspect - Swift Aura", AURA_SPEED_BONUS, AURA_REFRESH_TICKS));
                        }
                    }
            ) {
                @Override
                protected Listener getListener() {
                    return getDodgeListener(warlordsEntity, .1);
                }
            });
        }
    },
    VAMPIRIC("Vampiric", TextColor.color(242, 0, 0)) {
        private static final float LEECH_PERCENT = 0.03f;
        private static final double STEAL_RADIUS = 5;
        private static final float STEAL_PERCENT = 0.015f;
        private static final float MAX_STEAL_PERCENT = 0.3f;
        private static final int STEAL_DURATION = 100;

        @Override
        public void apply(WarlordsEntity warlordsEntity) {
            String selfModifierName = "Aspect - Vampiric (Stolen)";
            String drainModifierName = "Aspect - Vampiric Drain " + warlordsEntity.getUuid();
            Map<WarlordsEntity, Float> stolenFrom = new HashMap<>();
            Runnable updateSelfHealth = () -> {
                float totalStolen = 0;
                for (Float value : stolenFrom.values()) {
                    totalStolen += value;
                }
                warlordsEntity.getHealth().addModifier(FloatModifiable.ModifierType.ADDITIVE, selfModifierName, totalStolen);
                if (warlordsEntity.getCurrentHealth() > warlordsEntity.getMaxHealth()) {
                    warlordsEntity.setCurrentHealth(warlordsEntity.getMaxHealth());
                }
            };
            warlordsEntity.getCooldownManager().addCooldown(new PermanentCooldown<>(
                    "Aspect - Vampiric",
                    "VAMP",
                    Aspect.class,
                    null,
                    warlordsEntity,
                    CooldownTypes.BUFF,
                    cooldownManager -> {
                    },
                    false,
                    (cooldown, ticksElapsed) -> {
                        if (Aspect.isNegated(warlordsEntity)) {
                            return;
                        }
                        playAura(warlordsEntity, VAMPIRIC, ticksElapsed, ticksElapsed % 12 == 0 ? Particle.DAMAGE_INDICATOR : null);
                        if (ticksElapsed % 20 != 0) {
                            return;
                        }
                        // leech off target
                        WarlordsEntity target = getTarget(warlordsEntity);
                        if (target != null && target.isAlive() && target.isEnemy(warlordsEntity)) {
                            float drain = target.getMaxHealth() * LEECH_PERCENT;
                            target.addInstance(InstanceBuilder
                                    .damage()
                                    .cause(name)
                                    .source(warlordsEntity)
                                    .value(drain)
                                    .flags(InstanceFlags.TRUE_DAMAGE, InstanceFlags.RECURSIVE, InstanceFlags.DOT)
                            );
                            warlordsEntity.addInstance(InstanceBuilder
                                    .healing()
                                    .cause(name)
                                    .source(warlordsEntity)
                                    .value(drain)
                            );
                        }
                        // steal max health from nearby enemies
                        float maxSelfSteal = warlordsEntity.getMaxBaseHealth() * MAX_STEAL_PERCENT;
                        PlayerFilter.entitiesAround(warlordsEntity, STEAL_RADIUS, STEAL_RADIUS, STEAL_RADIUS)
                                    .aliveEnemiesOf(warlordsEntity)
                                    .forEach(enemy -> {
                                        float totalStolen = 0;
                                        for (Float value : stolenFrom.values()) {
                                            totalStolen += value;
                                        }
                                        float alreadyStolen = stolenFrom.getOrDefault(enemy, 0f);
                                        float amount = Math.min(
                                                enemy.getMaxBaseHealth() * STEAL_PERCENT,
                                                Math.min(enemy.getMaxBaseHealth() * MAX_STEAL_PERCENT - alreadyStolen, maxSelfSteal - totalStolen)
                                        );
                                        Optional<RegularCooldown> existing = new CooldownFilter<>(enemy, RegularCooldown.class)
                                                .filterCooldownName("Aspect - Vampiric Drain")
                                                .filterCooldownFrom(warlordsEntity)
                                                .findAny();
                                        existing.ifPresent(regularCooldown -> regularCooldown.setTicksLeft(STEAL_DURATION));
                                        if (amount <= 0) {
                                            return;
                                        }
                                        float newStolen = alreadyStolen + amount;
                                        stolenFrom.put(enemy, newStolen);
                                        enemy.getHealth().addModifier(FloatModifiable.ModifierType.ADDITIVE, drainModifierName, -newStolen);
                                        if (enemy.getCurrentHealth() > enemy.getMaxHealth()) {
                                            enemy.setCurrentHealth(enemy.getMaxHealth());
                                        }
                                        updateSelfHealth.run();
                                        warlordsEntity.setCurrentHealth(Math.min(warlordsEntity.getCurrentHealth() + amount, warlordsEntity.getMaxHealth()));
                                        if (existing.isPresent()) {
                                            return;
                                        }
                                        AtomicBoolean restored = new AtomicBoolean(false);
                                        Runnable restore = () -> {
                                            if (restored.getAndSet(true)) {
                                                return;
                                            }
                                            enemy.getHealth().removeModifier(drainModifierName);
                                            stolenFrom.remove(enemy);
                                            if (warlordsEntity.isAlive()) {
                                                updateSelfHealth.run();
                                            }
                                        };
                                        enemy.getCooldownManager().addCooldown(new RegularCooldown<>(
                                                "Aspect - Vampiric Drain",
                                                "DRAIN",
                                                Aspect.class,
                                                null,
                                                warlordsEntity,
                                                CooldownTypes.ASPECT,
                                                cooldownManager -> restore.run(),
                                                cooldownManager -> restore.run(),
                                                STEAL_DURATION,
                                                Collections.singletonList((drainCooldown, ticksLeft, ticksElapsed2) -> {
                                                    if (warlordsEntity.isDead()) {
                                                        drainCooldown.setTicksLeft(0);
                                                    }
                                                })
                                        ));
                                    });
                    }
            ));
        }

        @Nullable
        private WarlordsEntity getTarget(WarlordsEntity warlordsEntity) {
            if (!(warlordsEntity instanceof WarlordsNPC npc)) {
                return null;
            }
            AbstractMob mob = npc.getMob();
            if (mob == null) {
                return null;
            }
            Entity target = mob.getTarget();
            return target == null ? null : Warlords.getPlayer(target);
        }
    },

    ;

    public static final Aspect[] VALUES = values();
    public static final Aspect[] MOB_SPAWN_POOL = Arrays.stream(VALUES)
                                                        .filter(aspect -> aspect != EVASIVE && aspect != REGENERATIVE)
                                                        .toArray(Aspect[]::new);
    private static final int AURA_INTERVAL = 4;
    private static final double AURA_ORBIT_RADIUS = .75;
    private static final double[] AURA_HEIGHTS = {.3, 1, 1.7};
    private static final Map<Pair<Aspect, Aspect>, String> NAMING = new HashMap<>() {{
        put(new Pair<>(ARMOURED, null), "Shattering");
        put(new Pair<>(CHILLING, null), "Heated");
        put(new Pair<>(EVASIVE, null), "Insightful");
        put(new Pair<>(INFERNAL, null), "Divine");
        put(new Pair<>(JUGGERNAUT, null), "Indomitable");
        put(new Pair<>(REGENERATIVE, null), "Stagnant");
        put(new Pair<>(SWIFT, null), "Paralyzing");
        put(new Pair<>(VAMPIRIC, null), "Coagulated");
        put(new Pair<>(ARMOURED, CHILLING), "Fiery");
        put(new Pair<>(ARMOURED, EVASIVE), "Precise");
        put(new Pair<>(ARMOURED, INFERNAL), "Judgmental");
        put(new Pair<>(ARMOURED, JUGGERNAUT), "Implosive");
        put(new Pair<>(ARMOURED, REGENERATIVE), "Lifeless");
        put(new Pair<>(ARMOURED, SWIFT), "Inebriating");
        put(new Pair<>(ARMOURED, VAMPIRIC), "Curdled");
        put(new Pair<>(CHILLING, EVASIVE), "Heat-Seeking");
        put(new Pair<>(CHILLING, INFERNAL), "Jolly");
        put(new Pair<>(CHILLING, JUGGERNAUT), "Nuclear");
        put(new Pair<>(CHILLING, REGENERATIVE), "Fusing");
        put(new Pair<>(CHILLING, SWIFT), "Exhausted");
        put(new Pair<>(CHILLING, VAMPIRIC), "Saharan");
        put(new Pair<>(EVASIVE, INFERNAL), "Angry");
        put(new Pair<>(EVASIVE, JUGGERNAUT), "Blatant");
        put(new Pair<>(EVASIVE, REGENERATIVE), "Murderous");
        put(new Pair<>(EVASIVE, SWIFT), "Lazy");
        put(new Pair<>(EVASIVE, VAMPIRIC), "Concentrating");
        put(new Pair<>(INFERNAL, JUGGERNAUT), "Veiled");
        put(new Pair<>(INFERNAL, REGENERATIVE), "Fiery");
        put(new Pair<>(INFERNAL, SWIFT), "Heavy");
        put(new Pair<>(INFERNAL, VAMPIRIC), "Religious");
        put(new Pair<>(JUGGERNAUT, REGENERATIVE), "Obliterating");
        put(new Pair<>(JUGGERNAUT, SWIFT), "Sticky");
        put(new Pair<>(JUGGERNAUT, VAMPIRIC), "Gelatinous");
        put(new Pair<>(REGENERATIVE, SWIFT), "Acidic");
        put(new Pair<>(REGENERATIVE, VAMPIRIC), "Lethal");
        put(new Pair<>(SWIFT, VAMPIRIC), "Pillared");
    }};

    private static boolean isNegated(WarlordsEntity entity) {
        return entity.getCooldownManager().hasCooldown(AspectNegationCooldown.class);
    }

    /**
     * @return true if the damage instance was a proc (dot, reflected damage, etc.) rather than a direct hit
     */
    private static boolean isProc(WarlordsDamageHealingEvent event) {
        return event.getFlags().contains(InstanceFlags.RECURSIVE) || event.getFlags().contains(InstanceFlags.REFLECTIVE_DAMAGE);
    }

    private static Listener getDodgeListener(WarlordsEntity warlordsEntity, double chance) {
        return new Listener() {
            @EventHandler
            public void onDamageHeal(WarlordsDamageHealingEvent event) {
                if (Aspect.isNegated(warlordsEntity)) {
                    return;
                }
                if (!event.getWarlordsEntity().equals(warlordsEntity)) {
                    return;
                }
                if (event.isHealingInstance()) {
                    return;
                }
                if (ThreadLocalRandom.current().nextDouble() < chance) {
                    event.getSource().sendMessage(warlordsEntity.getColoredName().append(Component.text(" dodged your attack.", NamedTextColor.GRAY)));
                    event.setCancelled(true);
                }
            }
        };
    }

    private static void scaleEntity(WarlordsEntity warlordsEntity, double multiplier) {
        if (!(warlordsEntity.getEntity() instanceof LivingEntity livingEntity)) {
            return;
        }
        AttributeInstance scale = livingEntity.getAttribute(Attribute.SCALE);
        if (scale != null) {
            scale.setBaseValue(scale.getBaseValue() * multiplier);
        }
    }

    private static void refreshOrAdd(WarlordsEntity warlordsEntity, String cooldownName, int ticks, java.util.function.Supplier<AbstractCooldown<?>> cooldownSupplier) {
        Optional<RegularCooldown> existing = new CooldownFilter<>(warlordsEntity, RegularCooldown.class)
                .filterCooldownName(cooldownName)
                .findAny();
        if (existing.isPresent()) {
            existing.get().setTicksLeft(Math.max(existing.get().getTicksLeft(), ticks));
            return;
        }
        warlordsEntity.getCooldownManager().addCooldown(cooldownSupplier.get());
    }

    private static void playAura(WarlordsEntity warlordsEntity, Aspect aspect, int ticksElapsed, @Nullable Particle accent) {
        playAura(warlordsEntity, aspect, ticksElapsed, accent, 1);
    }

    private static void playAura(WarlordsEntity warlordsEntity, Aspect aspect, int ticksElapsed, @Nullable Particle accent, float dustSize) {
        if (ticksElapsed % AURA_INTERVAL != 0) {
            return;
        }
        double scale = getScale(warlordsEntity);
        double radius = AURA_ORBIT_RADIUS * scale;
        Location center = warlordsEntity.getLocation();
        Particle.DustOptions dust = new Particle.DustOptions(
                Color.fromRGB(aspect.textColor.red(), aspect.textColor.green(), aspect.textColor.blue()),
                dustSize
        );
        for (int i = 0; i < AURA_HEIGHTS.length; i++) {
            double angle = ticksElapsed * .15 + i * 2 * Math.PI / AURA_HEIGHTS.length;
            Location point = center.clone().add(Math.cos(angle) * radius, AURA_HEIGHTS[i] * scale, Math.sin(angle) * radius);
            EffectUtils.displayParticle(Particle.DUST, point, 1, 0, 0, 0, 0, dust);
        }
        if (accent != null) {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            Location point = center.clone().add(
                    random.nextDouble(-radius, radius),
                    random.nextDouble(0, 1.8 * scale),
                    random.nextDouble(-radius, radius)
            );
            EffectUtils.displayParticle(accent, point, 1, 0, 0, 0, 0);
        }
    }

    private static double getScale(WarlordsEntity warlordsEntity) {
        if (!(warlordsEntity.getEntity() instanceof LivingEntity livingEntity)) {
            return 1;
        }
        AttributeInstance scale = livingEntity.getAttribute(Attribute.SCALE);
        return scale == null ? 1 : scale.getValue();
    }

    private static void playRing(Location center, double radius, Particle particle, int points) {
        Location particleLocation = center.clone().add(0, .2, 0);
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * i / points;
            double x = Math.cos(angle) * radius;
            double z = Math.sin(angle) * radius;
            EffectUtils.displayParticle(particle, particleLocation.clone().add(x, 0, z), 1, 0, 0, 0, 0);
        }
    }

    @Nullable
    public static Aspect getRandomAspect(List<Aspect> excluding) {
        List<Aspect> aspects = Arrays.stream(VALUES)
                                     .filter(aspect -> !excluding.contains(aspect))
                                     .collect(Collectors.toList());
        Collections.shuffle(aspects);
        if (aspects.isEmpty()) {
            return null;
        }
        return aspects.get(0);
    }

    @Nonnull
    public static String getAspectName(@Nullable Aspect aspect1, @Nullable Aspect aspect2) {
        Pair<Aspect, Aspect> aspectAspectPair1 = new Pair<>(aspect1, aspect2);
        Pair<Aspect, Aspect> aspectAspectPair2 = new Pair<>(aspect2, aspect1);
        return NAMING.getOrDefault(aspectAspectPair1, NAMING.getOrDefault(aspectAspectPair2, ""));
    }

    public final String name;
    public final TextColor textColor;

    Aspect(String name, TextColor textColor) {
        this.name = name;
        this.textColor = textColor;
    }

    public void apply(WarlordsEntity warlordsEntity) {

    }

    public Aspect next() {
        return VALUES[(this.ordinal() + 1) % VALUES.length];
    }

    public static class AspectNegationCooldown extends RegularCooldown<AspectNegationCooldown> {

        public static void giveAspectNegationCooldown(WarlordsEntity from, WarlordsEntity to, int ticks) {
            new CooldownFilter<>(to, RegularCooldown.class)
                    .filterCooldownClass(AspectNegationCooldown.class)
                    .filterCooldownFrom(from)
                    .findAny()
                    .ifPresentOrElse(
                            regularCooldown -> regularCooldown.setTicksLeft(Math.min(regularCooldown.getTicksLeft() + ticks, ticks * 2)),
                            () -> to.getCooldownManager().addCooldown(new AspectNegationCooldown(from, ticks))
                    );
        }

        public AspectNegationCooldown(WarlordsEntity from, int ticksLeft) {
            super(
                    "Aspect Negation",
                    null,
                    AspectNegationCooldown.class,
                    null,
                    from,
                    CooldownTypes.ASPECT,
                    cooldownManager -> {
                    },
                    ticksLeft
            );
        }

    }

}
