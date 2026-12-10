package com.ebicep.warlords.pve.mobs.player;

import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownFilter;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Location;
import org.bukkit.Particle;

import java.util.Optional;

public class RequiemFortifyGuardian extends AbstractRequiemGuardian {

    private static final int RADIUS = 8;
    private static final float ALLY_DAMAGE_REDUCTION_PERCENT = 15;
    private static final float RESISTANCE_SHRED_PER_SECOND = 1;
    private static final int BUFF_DURATION_TICKS = 30;
    private static final int PULSE_INTERVAL_TICKS = 20;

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
        PlayerFilter.entitiesAround(warlordsNPC, RADIUS, RADIUS, RADIUS)
                    .aliveTeammatesOf(warlordsNPC)
                    .excluding(warlordsNPC)
                    .forEach(this::applyFortify);
        PlayerFilter.entitiesAround(warlordsNPC, RADIUS, RADIUS, RADIUS)
                    .aliveEnemiesOf(warlordsNPC)
                    .forEach(enemy -> {
                        enemy.setDamageResistance(enemy.getSpec().getDamageResistance() - RESISTANCE_SHRED_PER_SECOND);
                        EffectUtils.displayParticle(Particle.CRIT, enemy.getLocation().add(0, 1, 0), 6, .3, .4, .3, .1);
                    });
    }

    private void applyFortify(WarlordsEntity ally) {
        Optional<RegularCooldown> existing = new CooldownFilter<>(ally, RegularCooldown.class)
                .filterCooldownClass(FortifyData.class)
                .findFirst();
        if (existing.isPresent()) {
            existing.get().setTicksLeft(BUFF_DURATION_TICKS);
            return;
        }
        ally.getCooldownManager().addCooldown(new RegularCooldown<>(
                "Fortify",
                "FORT",
                FortifyData.class,
                new FortifyData(),
                warlordsNPC,
                CooldownTypes.BUFF,
                cooldownManager -> {
                },
                BUFF_DURATION_TICKS
        ).addModifier(Modifier.INCOMING_DAMAGE_BEFORE_INTERVENE, (event, currentDamageValue) -> currentDamageValue.addModifier(
                FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER,
                "Fortify",
                1 - ALLY_DAMAGE_REDUCTION_PERCENT / 100f
        )));
        EffectUtils.displayParticle(Particle.ENCHANTED_HIT, ally.getLocation().add(0, 1, 0), 10, .3, .4, .3, .05);
    }

    private static class FortifyData {
    }
}
