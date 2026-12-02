package com.ebicep.warlords.pve.mobs.zombie;

import com.ebicep.warlords.abilities.internal.Shield;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.events.player.ingame.WarlordsAddCooldownEvent;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownFilter;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownUtils;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.ChampionMob;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.List;
import java.util.Optional;

/**
 * Drains the shields of nearby enemies and reduces the shields they receive.
 */
public class Splicer extends AbstractMob implements ChampionMob {

    private static final double DRAIN_RADIUS = 10;
    private static final float DRAIN_PERCENT_PER_SECOND = 5;
    private static final int DRAIN_INTERVAL_TICKS = 20;
    private static final float SHIELD_RECEIVED_REDUCTION_PERCENT = 50;
    private static final int SHIELD_SAP_DURATION_TICKS = 3 * 20;
    private static final String SHIELD_SAP_NAME = "Shield Sap";

    private int drainTicks = 0;

    public Splicer(Location spawnLocation) {
        super(
                spawnLocation,
                "Splicer",
                12000,
                0.2f,
                20,
                500,
                700
        );
    }

    public Splicer(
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
        return Mob.SPLICER;
    }

    @Override
    public void onSpawn(PveOption option) {
        super.onSpawn(option);
        PermanentCooldown<Object> immunityCooldown = new PermanentCooldown<>(
                name + " Debuff Immunity",
                null,
                null,
                null,
                warlordsNPC,
                CooldownTypes.ABILITY,
                cooldownManager -> {
                },
                false,
                (cooldown, ticksElapsed) -> {
                }
        ) {
            @Override
            protected Listener getListener() {
                return CooldownUtils.getFullDebuffImmunityListener(warlordsNPC);
            }
        };
        warlordsNPC.getCooldownManager().addCooldown(immunityCooldown);
        warlordsNPC.addKnockbackModifier(warlordsNPC, "KB RES", -100, immunityCooldown);
        Utils.playGlobalSound(warlordsNPC.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 2, 1.4f);
    }

    @Override
    public void whileAlive(int ticksElapsed, PveOption option) {
        if (warlordsNPC == null || warlordsNPC.isDead() || !warlordsNPC.isActive()) {
            return;
        }
        drainTicks--;
        if (drainTicks > 0) {
            return;
        }
        drainTicks = DRAIN_INTERVAL_TICKS;

        EffectUtils.drawRing(warlordsNPC.getLocation(), DRAIN_RADIUS, 2, Particle.ELECTRIC_SPARK);
        PlayerFilter.entitiesAround(warlordsNPC, DRAIN_RADIUS, DRAIN_RADIUS, DRAIN_RADIUS)
                    .aliveEnemiesOf(warlordsNPC)
                    .forEach(enemy -> {
                        drainShields(enemy);
                        applyShieldSap(enemy);
                    });
    }

    private void drainShields(WarlordsEntity enemy) {
        List<RegularCooldown> shieldCooldowns = new CooldownFilter<>(enemy, RegularCooldown.class)
                .filter(RegularCooldown::hasTicksLeft)
                .filter(cooldown -> cooldown.getCooldownObject() instanceof Shield)
                .stream()
                .toList();
        if (shieldCooldowns.isEmpty()) {
            return;
        }
        for (RegularCooldown cooldown : shieldCooldowns) {
            Shield shield = (Shield) cooldown.getCooldownObject();
            shield.addShieldHealth(-shield.getMaxShieldHealth() * DRAIN_PERCENT_PER_SECOND / 100f);
            if (shield.getShieldHealth() <= 0) {
                cooldown.setTicksLeft(0);
            }
        }
        Shield.updateAbsorption(enemy);
        EffectUtils.playParticleLinkAnimation(enemy.getLocation(), warlordsNPC.getLocation(), Particle.ELECTRIC_SPARK);
        enemy.playSound(enemy.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_BREAK, 1, 0.6f);
    }

    private void applyShieldSap(WarlordsEntity enemy) {
        Optional<RegularCooldown> existing = new CooldownFilter<>(enemy, RegularCooldown.class)
                .filterCooldownClass(ShieldSapData.class) // any Splicer, so multiple Splicers don't stack the reduction
                .filter(RegularCooldown::hasTicksLeft)
                .findFirst();
        if (existing.isPresent()) {
            existing.get().setTicksLeft(SHIELD_SAP_DURATION_TICKS);
            return;
        }
        enemy.getCooldownManager().addCooldown(new RegularCooldown<>(
                SHIELD_SAP_NAME,
                "SAP",
                ShieldSapData.class,
                new ShieldSapData(),
                warlordsNPC,
                CooldownTypes.LOW_LEVEL_DEBUFF,
                cooldownManager -> {
                },
                SHIELD_SAP_DURATION_TICKS
        ) {
            @Override
            protected Listener getListener() {
                return new Listener() {
                    // runs before Shield's HIGHEST priority listener so the displayed absorption uses the reduced value
                    @EventHandler
                    public void onAddCooldown(WarlordsAddCooldownEvent event) {
                        if (event.isCancelled() || event.getWarlordsEntity() != enemy) {
                            return;
                        }
                        if (!(event.getAbstractCooldown().getCooldownObject() instanceof Shield shield)) {
                            return;
                        }
                        float multiplier = 1 - SHIELD_RECEIVED_REDUCTION_PERCENT / 100f;
                        shield.setMaxShieldHealth(shield.getMaxShieldHealth() * multiplier);
                        shield.setShieldHealth(shield.getShieldHealth() * multiplier);
                    }
                };
            }
        });
    }

    private static class ShieldSapData {
    }

}
