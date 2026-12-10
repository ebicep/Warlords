package com.ebicep.warlords.pve.mobs.player;

import com.ebicep.warlords.abilities.internal.DamageCheck;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.util.bukkit.EntitiesUtils;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class RequiemImpairGuardian extends AbstractRequiemGuardian {

    private static final int RADIUS = 10;
    private static final int MAX_TARGETS = 2;
    private static final float MIN_DAMAGE = 500;
    private static final float MAX_DAMAGE = 800;
    private static final float MAX_HEALTH_DAMAGE_PERCENT = 0.5f;
    private static final int PULSE_INTERVAL_TICKS = 40;

    private static final int BOW_COUNT = 4;
    private static final double BOW_ORBIT_RADIUS = 1.2;
    private static final double BOW_ORBIT_HEIGHT = 1.3;
    private static final double BOW_ORBIT_SPEED = Math.toRadians(6);

    private final List<ItemDisplay> bows = new ArrayList<>();
    private double orbitAngle = 0;

    public RequiemImpairGuardian(Location spawnLocation) {
        super(spawnLocation);
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.REQUIEM_IMPAIR_GUARDIAN;
    }

    @Override
    public void onSpawn(PveOption option) {
        super.onSpawn(option);
        for (int i = 0; i < BOW_COUNT; i++) {
            bows.add(groundLocation.getWorld().spawn(getBowLocation(i), ItemDisplay.class, display -> {
                display.setItemStack(new ItemStack(Material.BOW));
                display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                display.setBillboard(Display.Billboard.FIXED);
                display.setTeleportDuration(1);
                display.setPersistent(false);
                display.setBrightness(EntitiesUtils.MAX_BRIGHTNESS);
                display.setTransformation(new Transformation(
                        new Vector3f(),
                        new Quaternionf(),
                        new Vector3f(.7f),
                        new Quaternionf()
                ));
            }));
        }
    }

    @Override
    public void whileAlive(int ticksElapsed, PveOption option) {
        super.whileAlive(ticksElapsed, option);
        if (bows.isEmpty()) {
            return;
        }
        orbitAngle += BOW_ORBIT_SPEED;
        for (int i = 0; i < bows.size(); i++) {
            bows.get(i).teleport(getBowLocation(i));
        }
    }

    private Location getBowLocation(int index) {
        double angle = orbitAngle + Math.PI * 2 * index / BOW_COUNT;
        Location location = groundLocation.clone().add(Math.cos(angle) * BOW_ORBIT_RADIUS, BOW_ORBIT_HEIGHT, Math.sin(angle) * BOW_ORBIT_RADIUS);
        location.setYaw((float) Math.toDegrees(angle));
        location.setPitch(0);
        return location;
    }

    @Override
    public void cleanup(PveOption pveOption) {
        bows.forEach(ItemDisplay::remove);
        bows.clear();
        super.cleanup(pveOption);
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
        List<WarlordsEntity> targets = PlayerFilter.entitiesAround(warlordsNPC, RADIUS, RADIUS, RADIUS)
                                                   .aliveEnemiesOf(warlordsNPC)
                                                   .closestFirst(warlordsNPC)
                                                   .limit(MAX_TARGETS)
                                                   .toList();
        if (targets.isEmpty()) {
            return;
        }
        npc.faceLocation(targets.getFirst().getLocation());
        for (int i = 0; i < targets.size(); i++) {
            WarlordsEntity target = targets.get(i);
            float damage = ThreadLocalRandom.current().nextFloat(MIN_DAMAGE, MAX_DAMAGE)
                    + DamageCheck.clamp(target.getMaxHealth() * MAX_HEALTH_DAMAGE_PERCENT / 100f);
            target.addInstance(InstanceBuilder
                    .damage()
                    .cause("Impair")
                    .source(warlordsNPC)
                    .value(damage)
            );
            Location from = bows.isEmpty() ? warlordsNPC.getLocation().add(0, 1.5, 0) : bows.get(i % bows.size()).getLocation();
            EffectUtils.playParticleLinkAnimation(target.getLocation().add(0, 1, 0), from, Particle.SOUL_FIRE_FLAME, 0, -1);
        }
        Utils.playGlobalSound(warlordsNPC.getLocation(), Sound.ENTITY_ARROW_SHOOT, 2, .7f);
        Utils.playGlobalSound(warlordsNPC.getLocation(), Sound.ENTITY_SKELETON_SHOOT, 2, .6f);
    }
}
