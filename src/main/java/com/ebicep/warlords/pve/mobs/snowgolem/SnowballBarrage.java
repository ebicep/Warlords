package com.ebicep.warlords.pve.mobs.snowgolem;

import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.abilities.internal.AbstractProjectile;
import com.ebicep.warlords.abilities.internal.Damages;
import com.ebicep.warlords.abilities.internal.Shield;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.game.option.pve.wavedefense.events.fieldeffects.effects.BlackIce;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsNPC;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownFilter;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Snowball aimed at the mob's current target. Explodes on contact (entity or block), damaging enemies in
 * {@link #EXPLOSION_RADIUS}, stripping {@link #SHIELD_STRIP_PERCENT} of every active shield and launching them away.
 */
public class SnowballBarrage extends AbstractProjectile<SnowballBarrage, SnowballBarrage.SnowballStats> implements Damages<SnowballBarrage.DamageValues> {

    public static final float EXPLOSION_RADIUS = 5;
    public static final float SHIELD_STRIP_PERCENT = 0.10f;
    private static final double KNOCKBACK_HORIZONTAL = 1.2;
    private static final double KNOCKBACK_VERTICAL = 0.3;

    private final DamageValues damageValues = new DamageValues();
    private final SnowballStats stats = new SnowballStats();

    public SnowballBarrage() {
        super(AbstractAbilityBuilder.create("snowmanSnowball").pve());
    }

    @Override
    protected boolean onActivateInternal(@Nonnull WarlordsEntity shooter) {
        Location target = getTargetLocation(shooter);
        if (target == null) {
            return false;
        }
        Location start = shooter.getEyeLocation();
        Vector direction = target.toVector().subtract(start.toVector());
        if (direction.lengthSquared() < 0.01) {
            return false;
        }
        start.setDirection(direction);
        fire(shooter, start);
        return true;
    }

    @Nullable
    private static Location getTargetLocation(WarlordsEntity shooter) {
        if (!(shooter instanceof WarlordsNPC npc) || npc.getMob() == null) {
            return null;
        }
        Entity target = npc.getMob().getTarget();
        if (target == null || !target.isValid()) {
            return null;
        }
        return target instanceof LivingEntity living ? living.getEyeLocation().subtract(0, 0.3, 0) : target.getLocation();
    }

    @Override
    protected String getActivationSound() {
        return "entity.snowball.throw";
    }

    @Override
    protected float getSoundVolume() {
        return 2;
    }

    @Override
    protected float getSoundPitch() {
        return 0.6f;
    }

    @Override
    protected void playEffect(@Nonnull Location currentLocation, int ticksLived) {
        EffectUtils.displayParticle(Particle.ITEM_SNOWBALL, currentLocation, 3, 0.05, 0.05, 0.05, 0);
        EffectUtils.displayParticle(Particle.SNOWFLAKE, currentLocation, 2, 0.1, 0.1, 0.1, 0.01);
    }

    @Override
    protected int onHit(@Nonnull InternalProjectile projectile, @Nullable WarlordsEntity hit) {
        WarlordsEntity shooter = projectile.getShooter();
        Location center = hit != null ? hit.getLocation() : projectile.getCurrentLocation();

        Utils.playGlobalSound(center, "entity.generic.explode", 2, 0.7f);
        Utils.playGlobalSound(center, "block.snow.break", 2, 0.5f);
        EffectUtils.displayParticle(Particle.EXPLOSION, center, 1, 0, 0, 0, 0);
        EffectUtils.displayParticle(Particle.SNOWFLAKE, center, 80, 2, 1, 2, 0.15);
        EffectUtils.displayParticle(Particle.ITEM_SNOWBALL, center, 40, 1.5, 0.8, 1.5, 0.3);

        int playersHit = 0;
        for (WarlordsEntity target : PlayerFilter
                .entitiesAround(center, EXPLOSION_RADIUS, EXPLOSION_RADIUS, EXPLOSION_RADIUS)
                .aliveEnemiesOf(shooter)
                .excluding(projectile.getHit())
        ) {
            getProjectiles(projectile).forEach(p -> p.getHit().add(target));
            playersHit++;

            stripShields(target);
            target.addInstance(InstanceBuilder
                    .damage()
                    .ability(this)
                    .source(shooter)
                    .value(damageValues.snowballDamage)
            );

            Vector away = target.getLocation().toVector().subtract(center.toVector()).setY(0);
            if (away.lengthSquared() < 0.01) {
                // direct hit at the center, push along the snowball's travel direction
                away = projectile.getCurrentLocation().getDirection().setY(0);
            }
            if (away.lengthSquared() < 0.01) {
                away = new Vector(1, 0, 0);
            }
            Vector velocity = away.normalize().multiply(KNOCKBACK_HORIZONTAL).setY(KNOCKBACK_VERTICAL);
            new GameRunnable(target.getGame()) {
                @Override
                public void run() {
                    BlackIce.addSnowmanKnockback(target, name, velocity);
                }
            }.runTaskLater(1);
        }
        return playersHit;
    }

    private static void stripShields(WarlordsEntity target) {
        List<Shield> shields = new CooldownFilter<>(target, RegularCooldown.class)
                .filter(RegularCooldown::hasTicksLeft)
                .filterCooldownClassAndMapToObjectsOfClass(Shield.class)
                .toList();
        if (shields.isEmpty()) {
            return;
        }
        for (Shield shield : shields) {
            if (shield.getShieldHealth() > 0) {
                shield.addShieldHealth(-shield.getShieldHealth() * SHIELD_STRIP_PERCENT);
            }
        }
        Shield.updateAbsorption(target);
    }

    @Override
    public DamageValues getDamageValues() {
        return damageValues;
    }

    @Override
    public SnowballStats getAbilityStats() {
        return stats;
    }

    public static class DamageValues implements Value.ValueHolder {

        private final Value.RangedValue snowballDamage = new Value.RangedValue(500, 800);
        private final List<Value> values = List.of(snowballDamage);

        @Override
        public List<Value> getValues() {
            return values;
        }

    }

    public static class SnowballStats extends AbstractPiercingProjectileStats<SnowballBarrage, SnowballStats> {

        @Override
        public Class<SnowballStats> getClazz() {
            return SnowballStats.class;
        }

        @Override
        public SnowballStats create() {
            return new SnowballStats();
        }

    }
}
