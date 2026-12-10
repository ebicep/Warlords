package com.ebicep.warlords.pve.mobs.player;

import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.util.bukkit.LocationBuilder;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;

public class RequiemFortifyGuardian extends AbstractRequiemGuardian {

    private static final int RADIUS = 8;
    private static final double PULL_STRENGTH = 1.2;
    private static final double PULL_Y = 0.3;
    private static final int PULSE_INTERVAL_TICKS = 100;

    public RequiemFortifyGuardian(Location spawnLocation) {
        super(spawnLocation);
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.REQUIEM_FORTIFY_GUARDIAN;
    }

    @Override
    protected int getRadius() {
        return RADIUS;
    }

    @Override
    protected Particle getThemeParticle() {
        return Particle.CRIT;
    }

    @Override
    protected int getPulseIntervalTicks() {
        return PULSE_INTERVAL_TICKS;
    }

    @Override
    protected void pulse() {
        Location center = warlordsNPC.getLocation();
        PlayerFilter.entitiesAround(warlordsNPC, RADIUS, RADIUS, RADIUS)
                    .aliveEnemiesOf(warlordsNPC)
                    .forEach(target -> {
                        if (target.getLocation().distanceSquared(center) < 1) {
                            return;
                        }
                        target.setVelocity(
                                "Fortify",
                                new LocationBuilder(target.getLocation()).getVectorTowards(center).multiply(PULL_STRENGTH).setY(PULL_Y),
                                false
                        );
                    });
        EffectUtils.displayParticle(Particle.SWEEP_ATTACK, center.clone().add(0, 1, 0), 12, RADIUS / 2.0, .2, RADIUS / 2.0, 0);
        Utils.playGlobalSound(center, Sound.ENTITY_IRON_GOLEM_ATTACK, 2, .6f);
    }
}
