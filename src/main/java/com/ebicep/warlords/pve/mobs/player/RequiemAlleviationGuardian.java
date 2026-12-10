package com.ebicep.warlords.pve.mobs.player;

import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;

public class RequiemAlleviationGuardian extends AbstractRequiemGuardian {

    private static final int RADIUS = 6;
    private static final int MAX_TARGETS = 3;
    private static final float MISSING_HEALTH_HEAL_PERCENT = 4;
    private static final int PULSE_INTERVAL_TICKS = 40;

    public RequiemAlleviationGuardian(Location spawnLocation) {
        super(spawnLocation);
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.REQUIEM_ALLEVIATION_GUARDIAN;
    }

    @Override
    protected int getPulseIntervalTicks() {
        return PULSE_INTERVAL_TICKS;
    }

    @Override
    protected void pulse() {
        PlayerFilter.entitiesAround(warlordsNPC, RADIUS, RADIUS, RADIUS)
                    .aliveTeammatesOf(warlordsNPC)
                    .excluding(warlordsNPC)
                    .filter(ally -> ally.getCurrentHealth() < ally.getMaxHealth())
                    .leastAliveFirst()
                    .limit(MAX_TARGETS)
                    .forEach(ally -> {
                        ally.addInstance(InstanceBuilder
                                .healing()
                                .cause("Alleviation")
                                .source(warlordsNPC)
                                .value((ally.getMaxHealth() - ally.getCurrentHealth()) * MISSING_HEALTH_HEAL_PERCENT / 100f)
                        );
                        EffectUtils.displayParticle(Particle.HEART, ally.getLocation().add(0, 2, 0), 3, .3, .2, .3, 0);
                    });
        Utils.playGlobalSound(warlordsNPC.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 2, 1.2f);
    }
}
