package com.ebicep.warlords.pve.mobs.skeleton;

import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownFilter;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceFlags;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.ChampionMob;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;

import java.util.Optional;

/**
 * Links itself to the two closest allies, letting their damage pierce enemy damage reductions.
 */
public class Weaver extends AbstractMob implements ChampionMob {

    private static final double THREAD_RADIUS = 10;
    private static final int MAX_THREADED_ALLIES = 2;
    private static final int THREAD_INTERVAL_TICKS = 20;
    private static final int THREAD_DURATION_TICKS = 30;
    private static final String THREAD_NAME = "Piercing Thread";

    private int threadTicks = 0;

    public Weaver(Location spawnLocation) {
        super(
                spawnLocation,
                "Weaver",
                15000,
                0.1f,
                15,
                400,
                600
        );
    }

    public Weaver(
            Location spawnLocation,
            String name,
            int maxHealth,
            float walkSpeed,
            float damageResistance,
            float minMeleeDamage,
            float maxMeleeDamage
    ) {
        super(
                spawnLocation,
                name,
                maxHealth,
                walkSpeed,
                damageResistance,
                minMeleeDamage,
                maxMeleeDamage
        );
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.WEAVER;
    }

    @Override
    public void onSpawn(PveOption option) {
        super.onSpawn(option);
        warlordsNPC.addKnockbackModifier(warlordsNPC, "KB RES", -100, -1);
        Utils.playGlobalSound(warlordsNPC.getLocation(), Sound.ENTITY_SPIDER_AMBIENT, 2, 0.6f);
    }

    @Override
    public void whileAlive(int ticksElapsed, PveOption option) {
        if (warlordsNPC == null || warlordsNPC.isDead() || !warlordsNPC.isActive()) {
            return;
        }
        threadTicks--;
        if (threadTicks > 0) {
            return;
        }
        threadTicks = THREAD_INTERVAL_TICKS;

        PlayerFilter.entitiesAround(warlordsNPC, THREAD_RADIUS, THREAD_RADIUS, THREAD_RADIUS)
                    .aliveTeammatesOfExcludingSelf(warlordsNPC)
                    .closestFirst(warlordsNPC)
                    .limit(MAX_THREADED_ALLIES)
                    .forEach(this::applyThread);
    }

    private void applyThread(WarlordsEntity ally) {
        EffectUtils.playParticleLinkAnimation(ally.getLocation(), warlordsNPC.getLocation(), 230, 230, 230, 1);

        Optional<RegularCooldown> existing = new CooldownFilter<>(ally, RegularCooldown.class)
                .filterCooldownClass(ThreadData.class)
                .filterCooldownFrom(warlordsNPC)
                .filter(RegularCooldown::hasTicksLeft)
                .findFirst();
        if (existing.isPresent()) {
            existing.get().setTicksLeft(THREAD_DURATION_TICKS);
            return;
        }
        ally.getCooldownManager().addCooldown(new RegularCooldown<>(
                THREAD_NAME,
                "PIERCE",
                ThreadData.class,
                new ThreadData(),
                warlordsNPC,
                CooldownTypes.BUFF,
                cooldownManager -> {
                },
                THREAD_DURATION_TICKS,
                java.util.Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                    if (ticksElapsed % 10 == 0) {
                        EffectUtils.displayParticle(Particle.WHITE_ASH, ally.getLocation().add(0, 1.2, 0), 6, .3, .5, .3, 0);
                    }
                })
        ).addModifier(Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_VARIABLE_SET, event -> {
            // ignore both the target's damage reduction buffs and its passive (spec) damage reduction
            event.getFlags().add(InstanceFlags.IGNORE_DAMAGE_REDUCTION_ONLY);
            event.getFlags().add(InstanceFlags.IGNORE_SELF_RES);
        }));
    }

    private static class ThreadData {
    }

}
