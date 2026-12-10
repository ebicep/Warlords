package com.ebicep.warlords.pve.mobs.player;

import com.ebicep.warlords.abilities.internal.DamageCheck;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;

import java.util.concurrent.ThreadLocalRandom;

public class RequiemImpairGuardian extends AbstractRequiemGuardian {

    private static final int RADIUS = 10;
    private static final int MAX_TARGETS = 2;
    private static final float MIN_DAMAGE = 500;
    private static final float MAX_DAMAGE = 800;
    private static final float MAX_HEALTH_DAMAGE_PERCENT = 0.5f;
    private static final int PULSE_INTERVAL_TICKS = 40;

    public RequiemImpairGuardian(Location spawnLocation) {
        super(spawnLocation);
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.REQUIEM_IMPAIR_GUARDIAN;
    }

    @Override
    protected int getRadius() {
        return RADIUS;
    }

    @Override
    protected Particle getThemeParticle() {
        return Particle.SOUL_FIRE_FLAME;
    }

    @Override
    protected int getPulseIntervalTicks() {
        return PULSE_INTERVAL_TICKS;
    }

    @Override
    protected void pulse() {
        Location from = warlordsNPC.getLocation().add(0, .5, 0);
        PlayerFilter.entitiesAround(warlordsNPC, RADIUS, RADIUS, RADIUS)
                    .aliveEnemiesOf(warlordsNPC)
                    .closestFirst(warlordsNPC)
                    .limit(MAX_TARGETS)
                    .forEach(target -> {
                        float damage = ThreadLocalRandom.current().nextFloat(MIN_DAMAGE, MAX_DAMAGE)
                                + DamageCheck.clamp(target.getMaxHealth() * MAX_HEALTH_DAMAGE_PERCENT / 100f);
                        target.addInstance(InstanceBuilder
                                .damage()
                                .cause("Impair")
                                .source(warlordsNPC)
                                .value(damage)
                        );
                        EffectUtils.playParticleLinkAnimation(target.getLocation(), from, Particle.SOUL_FIRE_FLAME);
                    });
        Utils.playGlobalSound(warlordsNPC.getLocation(), Sound.ENTITY_SKELETON_SHOOT, 2, .6f);
    }
}
