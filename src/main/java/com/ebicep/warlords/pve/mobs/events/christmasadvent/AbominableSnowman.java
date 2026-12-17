package com.ebicep.warlords.pve.mobs.events.christmasadvent;

import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.game.option.pve.wavedefense.events.fieldeffects.effects.BlackIce;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.bosses.bossabilities.BossAbilityPhase;
import com.ebicep.warlords.pve.mobs.snowgolem.SnowballBarrage;
import com.ebicep.warlords.pve.mobs.tiers.BossMob;
import com.ebicep.warlords.util.bukkit.LocationUtils;
import com.ebicep.warlords.util.chat.ChatUtils;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.util.Vector;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static com.ebicep.warlords.util.warlords.GameRunnable.SECOND;

public class AbominableSnowman extends AbstractMob implements BossMob {

    private static final Particle.DustOptions WARNING_DUST = new Particle.DustOptions(Color.fromRGB(255, 60, 60), 1.5f);

    private static final int BOMBARDMENT_COOLDOWN = 10 * SECOND;
    private static final int ENRAGED_BOMBARDMENT_COOLDOWN = 6 * SECOND;
    private static final int BOMBARDMENT_FUSE = 2 * SECOND;
    private static final int BOMBARDMENT_RANDOM_BOMBS = 4;
    private static final double BOMBARDMENT_SPREAD = 15;
    private static final double BOMBARDMENT_RADIUS = 5;

    private static final int AVALANCHE_COOLDOWN = 15 * SECOND;
    private static final int AVALANCHE_FUSE = 30;
    private static final int AVALANCHE_RING_DELAY = 12;
    private static final double[] AVALANCHE_RINGS = {4, 8, 12};
    private static final double AVALANCHE_RING_HALF_WIDTH = 1.25;

    private static final int DEATH_FUSE = 2 * SECOND;
    private static final double DEATH_RADIUS = 9;

    private static final double EXPLOSION_HEIGHT = 4;

    private BossAbilityPhase enrage;
    private int nextBombardment = 5 * SECOND;
    private int nextAvalanche = AVALANCHE_COOLDOWN;

    public AbominableSnowman(Location spawnLocation) {
        super(spawnLocation, new SnowballBarrage());
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.ABOMINABLE_SNOWMAN;
    }

    @Override
    public Component getDescription() {
        return Component.text("Thief of Presents", NamedTextColor.WHITE);
    }

    @Override
    public TextColor getColor() {
        return NamedTextColor.AQUA;
    }

    @Override
    public double getMobScale() {
        return 3;
    }

    @Override
    public void onSpawn(PveOption option) {
        super.onSpawn(option);
        Utils.playGlobalSound(warlordsNPC.getLocation(), Sound.ENTITY_RAVAGER_ROAR, 500, 0.6f);
        enrage = new BossAbilityPhase(warlordsNPC, 50, () -> enrage(option));
    }

    @Override
    public void whileAlive(int ticksElapsed, PveOption option) {
        if (warlordsNPC.isDead()) {
            return;
        }
        enrage.initialize(warlordsNPC.getCurrentHealth());
        if (ticksElapsed >= nextBombardment) {
            nextBombardment = ticksElapsed + (enrage.isTriggered() ? ENRAGED_BOMBARDMENT_COOLDOWN : BOMBARDMENT_COOLDOWN);
            bombardment();
        }
        if (ticksElapsed >= nextAvalanche) {
            nextAvalanche = ticksElapsed + AVALANCHE_COOLDOWN;
            avalanche();
        }
    }

    private void enrage(PveOption option) {
        Location location = warlordsNPC.getLocation();
        ChatUtils.sendTitleToGamePlayers(
                option.getGame(),
                Component.empty(),
                Component.text("The Abominable Snowman is enraged!", NamedTextColor.RED),
                10, 40, 10
        );
        Utils.playGlobalSound(location, Sound.ENTITY_RAVAGER_ROAR, 500, 0.4f);
        playExplosion(location, 4);
        int snowmen = 3 + option.playerCount();
        for (int i = 0; i < snowmen; i++) {
            option.spawnNewMob(Mob.SNOWMAN.createMob(location));
        }
    }

    private void bombardment() {
        Location center = warlordsNPC.getLocation();
        Utils.playGlobalSound(center, Sound.ENTITY_SNOW_GOLEM_SHOOT, 2, 0.3f);
        List<Location> bombs = new ArrayList<>();
        for (WarlordsEntity player : PlayerFilter.playingGame(warlordsNPC.getGame()).aliveEnemiesOf(warlordsNPC)) {
            bombs.add(LocationUtils.getGroundLocation(player.getLocation()));
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < BOMBARDMENT_RANDOM_BOMBS; i++) {
            bombs.add(LocationUtils.getGroundLocation(center.clone().add(
                    random.nextDouble(-BOMBARDMENT_SPREAD, BOMBARDMENT_SPREAD),
                    1,
                    random.nextDouble(-BOMBARDMENT_SPREAD, BOMBARDMENT_SPREAD)
            )));
        }
        new GameRunnable(warlordsNPC.getGame()) {
            int ticks = 0;

            @Override
            public void run() {
                if (warlordsNPC.isDead()) {
                    cancel();
                    return;
                }
                if (ticks >= BOMBARDMENT_FUSE) {
                    bombs.forEach(bomb -> explode("Snow Bombardment", bomb, BOMBARDMENT_RADIUS, 900, 1300));
                    cancel();
                    return;
                }
                if (ticks % 5 == 0) {
                    double height = 12 * (1 - (double) ticks / BOMBARDMENT_FUSE);
                    for (Location bomb : bombs) {
                        playWarningRing(bomb, BOMBARDMENT_RADIUS);
                        EffectUtils.displayParticle(Particle.ITEM_SNOWBALL, bomb.clone().add(0, height, 0), 15, 0.4, 0.4, 0.4, 0);
                    }
                }
                ticks++;
            }
        }.runTaskTimer(0, 0);
    }

    private void avalanche() {
        Location center = LocationUtils.getGroundLocation(warlordsNPC.getLocation());
        Utils.playGlobalSound(center, Sound.ENTITY_RAVAGER_STUNNED, 2, 0.5f);
        new GameRunnable(warlordsNPC.getGame()) {
            int ticks = 0;
            int ring = 0;

            @Override
            public void run() {
                if (warlordsNPC.isDead()) {
                    cancel();
                    return;
                }
                if (ticks % 5 == 0) {
                    for (int i = ring; i < AVALANCHE_RINGS.length; i++) {
                        playWarningRing(center, AVALANCHE_RINGS[i]);
                    }
                }
                if (ticks >= AVALANCHE_FUSE + ring * AVALANCHE_RING_DELAY) {
                    explodeRing(center, AVALANCHE_RINGS[ring++]);
                    if (ring == AVALANCHE_RINGS.length) {
                        cancel();
                        return;
                    }
                }
                ticks++;
            }
        }.runTaskTimer(0, 0);
    }

    private void explodeRing(Location center, double radius) {
        int explosions = (int) (radius * 2);
        for (int i = 0; i < explosions; i++) {
            double angle = Math.PI * 2 * i / explosions;
            Location location = center.clone().add(Math.cos(angle) * radius, 0.5, Math.sin(angle) * radius);
            EffectUtils.displayParticle(Particle.EXPLOSION, location, 1);
            EffectUtils.displayParticle(Particle.SNOWFLAKE, location, 6, 0.4, 0.5, 0.4, 0.1);
        }
        Utils.playGlobalSound(center, Sound.ENTITY_GENERIC_EXPLODE, 2, 0.6f);
        double outerRadius = radius + AVALANCHE_RING_HALF_WIDTH;
        for (WarlordsEntity target : PlayerFilter
                .entitiesAround(center, outerRadius, EXPLOSION_HEIGHT, outerRadius)
                .aliveEnemiesOf(warlordsNPC)
        ) {
            double distance = target.getLocation().toVector().subtract(center.toVector()).setY(0).length();
            if (Math.abs(distance - radius) <= AVALANCHE_RING_HALF_WIDTH) {
                hit("Avalanche", center, target, 800, 1100);
            }
        }
    }

    @Override
    public void onDeath(WarlordsEntity killer, Location deathLocation, @Nonnull PveOption option) {
        super.onDeath(killer, deathLocation, option);
        Location center = LocationUtils.getGroundLocation(deathLocation);
        new GameRunnable(option.getGame()) {
            int ticks = 0;

            @Override
            public void run() {
                if (ticks >= DEATH_FUSE) {
                    explode("Meltdown", center, DEATH_RADIUS, 1500, 2000);
                    cancel();
                    return;
                }
                if (ticks % 5 == 0) {
                    playWarningRing(center, DEATH_RADIUS);
                    EffectUtils.displayParticle(Particle.SNOWFLAKE, center.clone().add(0, 1, 0), 30, 0.6, 1, 0.6, 0.1);
                    Utils.playGlobalSound(center, Sound.BLOCK_NOTE_BLOCK_HAT, 2, 0.5f + ticks / (float) DEATH_FUSE);
                }
                ticks++;
            }
        }.runTaskTimer(0, 0);
    }

    private void explode(String cause, Location center, double radius, float minDamage, float maxDamage) {
        playExplosion(center, radius);
        for (WarlordsEntity target : PlayerFilter
                .entitiesAround(center, radius, EXPLOSION_HEIGHT, radius)
                .aliveEnemiesOf(warlordsNPC)
        ) {
            hit(cause, center, target, minDamage, maxDamage);
        }
    }

    private void hit(String cause, Location center, WarlordsEntity target, float minDamage, float maxDamage) {
        target.addInstance(InstanceBuilder
                .damage()
                .cause(cause)
                .source(warlordsNPC)
                .min(minDamage)
                .max(maxDamage)
        );
        Vector away = target.getLocation().toVector().subtract(center.toVector()).setY(0);
        if (away.lengthSquared() > 0.01) {
            away.normalize();
        }
        BlackIce.addSnowmanKnockback(target, cause, away.setY(0.6));
    }

    public static void playExplosion(Location center, double radius) {
        Utils.playGlobalSound(center, Sound.ENTITY_GENERIC_EXPLODE, 2, 0.6f);
        Utils.playGlobalSound(center, Sound.BLOCK_SNOW_BREAK, 2, 0.5f);
        Location location = center.clone().add(0, 0.5, 0);
        double offset = radius / 3;
        EffectUtils.displayParticle(Particle.EXPLOSION, location, (int) radius, offset, 0.5, offset, 0);
        EffectUtils.displayParticle(Particle.SNOWFLAKE, location, 60, offset, 1, offset, 0.15);
        EffectUtils.displayParticle(Particle.ITEM_SNOWBALL, location, 40, offset, 0.8, offset, 0.3);
    }

    public static void playWarningRing(Location center, double radius) {
        int points = (int) (radius * 8);
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2 * i / points;
            EffectUtils.displayParticle(
                    Particle.DUST,
                    center.clone().add(Math.cos(angle) * radius, 0.25, Math.sin(angle) * radius),
                    1,
                    WARNING_DUST
            );
        }
    }

}
