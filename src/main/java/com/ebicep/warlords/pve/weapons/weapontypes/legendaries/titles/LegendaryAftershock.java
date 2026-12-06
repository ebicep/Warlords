package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.player.ingame.instances.InstanceFlags;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.PassiveCounter;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.springframework.data.annotation.Transient;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

public class LegendaryAftershock extends AbstractLegendaryWeapon implements PassiveCounter {

    private static final class AftershockSession {
        Instant nextReadyAt = Instant.EPOCH;
    }

    @Transient
    private int radius;
    @Transient
    private int durationSeconds;
    @Transient
    private int tickIntervalTicks;
    @Transient
    private int cooldownSeconds;

    @Transient
    private float slowPercent;

    @Transient
    private float thresholdPercent;
    @Transient
    private float thresholdPercentDecreasePerLevel;

    @Transient
    private float zoneDamagePercent;
    @Transient
    private float zoneDamagePercentPerLevel;

    @Transient
    private AftershockSession session;

    public LegendaryAftershock() {
    }

    public LegendaryAftershock(UUID uuid) {
        super(uuid);
    }

    public LegendaryAftershock(AbstractLegendaryWeapon copy) {
        super(copy);
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);

        this.session = new AftershockSession();
        final AftershockSession session = this.session;

        player.getCooldownManager().addCooldown(new PermanentCooldown<>(
                        "Aftershock",
                        null,
                        LegendaryAftershock.class,
                        null,
                        player,
                        CooldownTypes.WEAPON,
                        cm -> {
                        },
                        false
                ).addModifier(
                        Modifier.ON_OUTGOING_DAMAGE,
                        (event, currentDamageValue, isCrit) -> {
                            Instant now = Instant.now();
                            if (now.isBefore(session.nextReadyAt)) {
                                return;
                            }

                            float targetMax = event.getWarlordsEntity().getMaxHealth();
                            if (targetMax <= 0) {
                                return;
                            }
                            float threshold = targetMax * (getThresholdPercent() / 100f);
                            if (currentDamageValue < threshold) {
                                return;
                            }

                            Location center = event.getWarlordsEntity().getLocation();
                            if (center.getWorld() == null) {
                                return;
                            }

                            float totalZoneDamage = currentDamageValue * (getZoneDamagePercent() / 100f);
                            spawnAftershockZone(player, center.clone(), totalZoneDamage);
                            session.nextReadyAt = now.plus(cooldownSeconds, ChronoUnit.SECONDS);
                        })
        );
    }

    private void spawnAftershockZone(WarlordsPlayer owner, Location center, float totalDamage) {
        int totalTicks = Math.max(1, (durationSeconds * 20) / tickIntervalTicks);
        float damagePerTick = totalDamage / totalTicks;

        new GameRunnable(owner.getGame()) {
            int ticks = 0;

            @Override
            public void run() {
                if (owner.isDead() || center.getWorld() == null) {
                    this.cancel();
                    return;
                }

                PlayerFilter.entitiesAround(center, radius, radius, radius)
                        .aliveEnemiesOf(owner)
                        .forEach(enemy -> {
                            enemy.addInstance(InstanceBuilder
                                    .damage()
                                    .cause("Aftershock")
                                    .source(owner)
                                    .min(damagePerTick)
                                    .max(damagePerTick)
                                    .flags(
                                            InstanceFlags.NO_HEALING_ORBS,
                                            InstanceFlags.NO_HEALING_LEECH,
                                            InstanceFlags.NO_LUST_HEALING,
                                            InstanceFlags.DOT
                                    )
                            );
                            enemy.addSpeedModifier(owner, "Aftershock", -slowPercent, durationSeconds * 20);
                        });
                EffectUtils.drawRing(center, radius, 2, Particle.FLAME);

                ticks++;
                if (ticks >= totalTicks) {
                    this.cancel();
                }
            }
        }.runTaskTimer(0, tickIntervalTicks);
    }

    private float getThresholdPercentAtLevel(int level) {
        return Math.max(1f, thresholdPercent - thresholdPercentDecreasePerLevel * level);
    }

    private float getThresholdPercent() {
        return getThresholdPercentAtLevel(getTitleLevel());
    }

    private float getZoneDamagePercentAtLevel(int level) {
        return zoneDamagePercent + zoneDamagePercentPerLevel * level;
    }

    private float getZoneDamagePercent() {
        return getZoneDamagePercentAtLevel(getTitleLevel());
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        radius = getValue("radius", int.class);
        durationSeconds = getValue("durationSeconds", int.class);
        tickIntervalTicks = getValue("tickIntervalTicks", int.class);
        cooldownSeconds = getValue("cooldownSeconds", int.class);
        slowPercent = getValue("slowPercent", float.class);
        thresholdPercent = getValue("thresholdPercent", float.class);
        thresholdPercentDecreasePerLevel = getValue("thresholdPercentDecreasePerLevel", float.class);
        zoneDamagePercent = getValue("zoneDamagePercent", float.class);
        zoneDamagePercentPerLevel = getValue("zoneDamagePercentPerLevel", float.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                getThresholdPercentAtLevel(titleLevel),
                radius,
                (float) durationSeconds,
                getZoneDamagePercentAtLevel(titleLevel),
                slowPercent,
                (float) cooldownSeconds
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.AFTERSHOCK;
    }

    @Override
    public void cleanup() {
        this.session = null;
        super.cleanup();
    }

    @Override
    public int getCounter() {
        if (session == null) {
            return 0;
        }
        Instant now = Instant.now();
        return now.isBefore(session.nextReadyAt) ? (int) Math.ceil(ChronoUnit.MILLIS.between(now, session.nextReadyAt) / 1000d) : 0;
    }
}