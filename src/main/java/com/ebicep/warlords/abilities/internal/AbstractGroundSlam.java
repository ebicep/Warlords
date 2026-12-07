package com.ebicep.warlords.abilities.internal;

import com.ebicep.warlords.abilities.internal.icon.PurpleAbilityIcon;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.game.option.marker.FlagHolder;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.player.ingame.instances.InstanceFlags;
import com.ebicep.warlords.util.bukkit.LocationUtils;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.util.Vector;
import org.springframework.data.mongodb.core.mapping.Field;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public abstract class AbstractGroundSlam extends AbstractAbility implements PurpleAbilityIcon, HitBox, AbilityStats<AbstractGroundSlam, AbstractGroundSlam.AbstractGroundSlamStats> {

    protected boolean trueDamage = false;
    private final AbstractGroundSlamStats stats = new AbstractGroundSlamStats();
    private FloatModifiable slamSize = new FloatModifiable(6);
    private float velocity = 1.25f;
    private FloatModifiable masterSecondSlamDamagePercent;

    public AbstractGroundSlam(AbstractAbilityBuilder builder) {
        super(builder);
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.velocity = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("velocity"), float.class);
        this.slamSize = new FloatModifiable(ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("slamSize"), float.class));
        this.masterSecondSlamDamagePercent = loadUpgradeValue("master.secondSlamDamagePercent");
    }

    @Override
    protected boolean onActivateInternal(@Nonnull WarlordsEntity wp) {
        Utils.playGlobalSound(wp.getLocation(), "warrior.groundslam.activation", 2, 1);

        UUID abilityUUID = UUID.randomUUID();
        activateAbility(wp, 1, abilityUUID, false);

        if (pveMasterUpgrade || pveMasterUpgrade2) {
            wp.setVelocity(name, new Vector(0, 1.2, 0), true);
            new GameRunnable(wp.getGame()) {
                boolean wasOnGround = true;
                int counter = 0;

                @Override
                public void run() {
                    counter++;
                    // if player never lands in the span of 10 seconds, remove damage.
                    if (counter == 200 || wp.isDead()) {
                        this.cancel();
                    }

                    boolean hitGround = wp.getEntity().isOnGround();

                    if (wasOnGround && !hitGround) {
                        wasOnGround = false;
                    }

                    if (!wasOnGround && hitGround) {
                        wasOnGround = true;

                        Utils.playGlobalSound(wp.getLocation(), Sound.ENTITY_IRON_GOLEM_DEATH, 2, 0.2f);
                        Utils.playGlobalSound(wp.getLocation(), "warrior.groundslam.activation", 2, 0.8f);
                        activateAbility(wp, pveMasterUpgrade ? masterSecondSlamDamagePercent.getCalculatedValue() / 100 : 1f, abilityUUID, true);
                        this.cancel();
                    }
                }
            }.runTaskTimer(0, 0);
        }
        return true;
    }

    @Override
    public List<Object> getDescriptionVariables() {
        return List.of(getSlamDamage());
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(masterSecondSlamDamagePercent);
    }

    @Override
    public void runEveryTick(@Nullable WarlordsEntity warlordsEntity) {
        slamSize.tick();
        super.runEveryTick(warlordsEntity);
    }

    protected void activateAbility(@Nonnull WarlordsEntity wp, float damageMultiplier, UUID abilityUUID, boolean second) {
        List<List<Location>> fallingBlockLocations = new ArrayList<>();
        Location center = wp.getLocation();
        center.setYaw(0);
        Set<WarlordsEntity> currentPlayersHit = new HashSet<>();
        Location location = wp.getLocation();

        float radius = slamSize.getCalculatedValue();
        for (int i = 0; i < radius; i++) {
            fallingBlockLocations.add(LocationUtils.getCircle(location, i, (i * ((int) (Math.PI * 2)))));
        }

        fallingBlockLocations.get(0).add(center);

        int totalRings = fallingBlockLocations.size();
        new GameRunnable(wp.getGame()) {

            final ThreadLocalRandom random = ThreadLocalRandom.current();
            int ringIndex = 0;

            @Override
            public void run() {
                for (List<Location> fallingBlockLocation : fallingBlockLocations) {
                    float hitWidth = ringIndex == totalRings - 1 ? 0.6f : 0.7f;
                    ringIndex++;
                    for (Location location : fallingBlockLocation) {
                        if (random.nextDouble() < 0.4) {
                            Utils.addFallingBlock(location);
                        }
                        // Damage
                        for (WarlordsEntity slamTarget : PlayerFilter
                                .entitiesAroundRectangle(location.clone().add(0, -.75, 0), hitWidth, 4.5, hitWidth)
                                .aliveEnemiesOf(wp)
                                .excluding(currentPlayersHit)
                        ) {
                            stats.playersHit++;
                            if (slamTarget.hasFlag()) {
                                stats.carrierHit++;
                            }
                            currentPlayersHit.add(slamTarget);
                            Value.RangedValueCritable slamDamage = getSlamDamage();
                            slamTarget.addInstance(InstanceBuilder
                                    .damage()
                                    .ability(AbstractGroundSlam.this)
                                    .source(wp)
                                    .min(slamDamage.getMinValue() * damageMultiplier)
                                    .max(slamDamage.getMaxValue() * damageMultiplier)
                                    .crit(slamDamage)
                                    .flag(InstanceFlags.TRUE_DAMAGE, trueDamage)
                                    .uuid(abilityUUID)
                            ).ifPresent(finalEvent -> {
                                if (slamTarget.getCooldownManager().hasCooldownExtends(AbstractTimeWarp.class) && FlagHolder.playerNearFlag(slamTarget)) {
                                    stats.warpsKnockbacked++;
                                }

                                Location loc = slamTarget.getLocation();
                                Vector v = wp.getLocation().toVector().subtract(loc.toVector()).normalize().multiply(-velocity).setY(0.25);
                                new GameRunnable(wp.getGame()) {
                                    @Override
                                    public void run() {
                                        slamTarget.setVelocity(name, v, false);
                                    }
                                }.runTaskLater(1);
                            });
                        }
                    }

                    fallingBlockLocations.remove(fallingBlockLocation);
                    break;
                }

                if (fallingBlockLocations.isEmpty()) {
                    if (second) {
                        onSecondSlamHit(wp, currentPlayersHit);
                    }
                    this.cancel();
                }
            }

        }.runTaskTimer(0, 2);
    }

    public abstract Value.RangedValueCritable getSlamDamage();

    protected void onSecondSlamHit(WarlordsEntity wp, Set<WarlordsEntity> playersHit) {

    }

    @Override
    public FloatModifiable getHitBoxRadius() {
        return slamSize;
    }

    @Override
    public AbstractGroundSlamStats getAbilityStats() {
        return stats;
    }

    public float getVelocity() {
        return velocity;
    }

    public void setVelocity(float velocity) {
        this.velocity = velocity;
    }

    public void setTrueDamage(boolean trueDamage) {
        this.trueDamage = trueDamage;
    }

    public FloatModifiable getMasterSecondSlamDamagePercent() {
        return masterSecondSlamDamagePercent;
    }

    public static class AbstractGroundSlamStats extends AbstractAbilityStats<AbstractGroundSlam, AbstractGroundSlamStats> {

        @Field("targets_hit")
        private int playersHit = 0;
        @Field("carrier_hit")
        private int carrierHit = 0;
        @Field("warps_knockbacked")
        private int warpsKnockbacked = 0;

        @Override
        public Class<AbstractGroundSlamStats> getClazz() {
            return AbstractGroundSlamStats.class;
        }

        @Override
        public List<AbilityStatDisplay> getStatsDisplay() {
            List<AbilityStatDisplay> statsDisplay = new ArrayList<>(super.getStatsDisplay());
            statsDisplay.add(new AbilityStatDisplay("Targets Hit", playersHit));
            statsDisplay.add(new AbilityStatDisplay("Carrier Hit", carrierHit));
            statsDisplay.add(new AbilityStatDisplay("Warps Knockbacked", warpsKnockbacked));
            return statsDisplay;
        }

        @Override
        public AbstractGroundSlamStats merge(AbstractGroundSlamStats other, int multiplier) {
            AbstractGroundSlamStats stats = super.merge(other, multiplier);
            stats.playersHit = this.playersHit + other.playersHit * multiplier;
            stats.carrierHit = this.carrierHit + other.carrierHit * multiplier;
            stats.warpsKnockbacked = this.warpsKnockbacked + other.warpsKnockbacked * multiplier;
            return stats;
        }

        @Override
        public AbstractGroundSlamStats create() {
            return new AbstractGroundSlamStats();
        }

    }

}
