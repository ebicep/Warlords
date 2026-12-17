package com.ebicep.warlords.pve.mobs.snowgolem;

import com.ebicep.warlords.events.player.ingame.WarlordsDeathEvent;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.game.option.pve.wavedefense.events.fieldeffects.effects.BlackIce;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.events.christmasadvent.AbominableSnowman;
import com.ebicep.warlords.pve.mobs.tiers.AdvancedMob;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.util.Vector;

import static com.ebicep.warlords.util.warlords.GameRunnable.SECOND;

public class VolatileSnowman extends AbstractMob implements AdvancedMob {

    private static final String EXPLOSION_NAME = "Snow Blast";
    private static final double TRIGGER_RADIUS = 5;
    private static final double EXPLOSION_RADIUS = 7;
    private static final int FUSE = SECOND;
    private static final double KNOCKBACK_HORIZONTAL = 5;
    private static final double KNOCKBACK_VERTICAL = 1.5;

    private int fuseTicks = -1;

    public VolatileSnowman(Location spawnLocation) {
        super(spawnLocation);
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.VOLATILE_SNOWMAN;
    }

    @Override
    public double getMobScale() {
        return 1.4;
    }

    @Override
    public void whileAlive(int ticksElapsed, PveOption option) {
        if (warlordsNPC.isDead()) {
            return;
        }
        Location location = warlordsNPC.getLocation();
        if (fuseTicks < 0) {
            boolean playerNear = PlayerFilter
                    .entitiesAround(location, TRIGGER_RADIUS, TRIGGER_RADIUS, TRIGGER_RADIUS)
                    .aliveEnemiesOf(warlordsNPC)
                    .stream()
                    .findAny()
                    .isPresent();
            if (!playerNear) {
                return;
            }
            fuseTicks = 0;
            Utils.playGlobalSound(location, Sound.ENTITY_CREEPER_PRIMED, 2, 0.5f);
        }
        if (fuseTicks >= FUSE) {
            explode(location);
            return;
        }
        if (fuseTicks % 10 == 0) {
            AbominableSnowman.playWarningRing(location, EXPLOSION_RADIUS);
        }
        fuseTicks++;
    }

    private void explode(Location center) {
        AbominableSnowman.playExplosion(center, EXPLOSION_RADIUS);
        for (WarlordsEntity target : PlayerFilter
                .entitiesAround(center, EXPLOSION_RADIUS, EXPLOSION_RADIUS, EXPLOSION_RADIUS)
                .aliveEnemiesOf(warlordsNPC)
        ) {
            target.addInstance(InstanceBuilder
                    .damage()
                    .cause(EXPLOSION_NAME)
                    .source(warlordsNPC)
                    .min(3000)
                    .max(4000)
            );
            Vector away = target.getLocation().toVector().subtract(center.toVector()).setY(0);
            if (away.lengthSquared() < 0.01) {
                away = new Vector(1, 0, 0);
            }
            Vector velocity = away.normalize().multiply(KNOCKBACK_HORIZONTAL).setY(KNOCKBACK_VERTICAL);
            new GameRunnable(target.getGame()) {
                @Override
                public void run() {
                    BlackIce.addSnowmanKnockback(target, EXPLOSION_NAME, velocity);
                }
            }.runTaskLater(1);
        }
        warlordsNPC.die(warlordsNPC, WarlordsDeathEvent.DeathInfoBuilder.create().setForced(true));
    }
}
