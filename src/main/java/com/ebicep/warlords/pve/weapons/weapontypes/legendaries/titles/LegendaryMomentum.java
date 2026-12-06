package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.PassiveCounter;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Location;
import org.springframework.data.annotation.Transient;

import java.util.List;
import java.util.UUID;

public class LegendaryMomentum extends AbstractLegendaryWeapon implements PassiveCounter {

    @Transient
    private float maxDamageReductionPercent;

    @Transient
    private float damagePerStackPercent;
    @Transient
    private float damageReductionPerStackPercent;

    @Transient
    private int maxStacks;
    @Transient
    private int maxStacksPerLevel;

    @Transient
    private int gainIntervalTicks;

    @Transient
    private int decayPerSecond;
    @Transient
    private int decayIntervalTicks;

    public static final double MOVE_EPSILON_SQ = 0.01;

    @Transient
    private int stacks = 0;
    @Transient
    private int gainCountdown;
    @Transient
    private int decayCountdown;
    @Transient
    private Location lastLoc = null;

    public LegendaryMomentum() {
    }

    public LegendaryMomentum(UUID uuid) {
        super(uuid);
    }

    public LegendaryMomentum(AbstractLegendaryWeapon copy) {
        super(copy);
    }

    private int getMaxStacks() {
        return getMaxStacksAtLevel(getTitleLevel());
    }

    private int getMaxStacksAtLevel(int level) {
        return maxStacks + maxStacksPerLevel * level;
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        damagePerStackPercent = getValue("damagePerStackPercent", float.class);
        damageReductionPerStackPercent = getValue("damageReductionPerStackPercent", float.class);
        maxStacks = getValue("maxStacks", int.class);
        maxStacksPerLevel = getValue("maxStacksPerLevel", int.class);
        gainIntervalTicks = getValue("gainIntervalTicks", int.class);
        decayPerSecond = getValue("decayPerSecond", int.class);
        maxDamageReductionPercent = getValue("maxDamageReductionPercent", float.class);
        decayIntervalTicks = 20 / decayPerSecond;
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                gainIntervalTicks,
                getMaxStacksAtLevel(titleLevel),
                damagePerStackPercent,
                damageReductionPerStackPercent,
                decayPerSecond
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.MOMENTUM;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);
        lastLoc = null;
        gainCountdown = gainIntervalTicks;
        decayCountdown = decayIntervalTicks;

        player.getCooldownManager().addCooldown(new PermanentCooldown<>(
                "Momentum",
                null,
                LegendaryMomentum.class,
                null,
                player,
                CooldownTypes.WEAPON,
                cm -> {},
                false
        ).addModifier(
                Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE,
                (event, currentDamageValue) -> {
                    float mul = 1f + (stacks * damagePerStackPercent) / 100f;
                    currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), mul);
                }
        ).addModifier(
                Modifier.MODIFY_INCOMING_DAMAGE_AFTER_INTERVENE,
                (event, currentDamageValue) -> {
                    float dr = (stacks * damageReductionPerStackPercent) / 100f;
                    dr = Math.min(dr, maxDamageReductionPercent / 100f);
                    currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), (1f - dr));
                }
        ));

        new GameRunnable(player.getGame()) {
            @Override
            public void run() {
                if (!player.isOnline() || player.isDead()) {
                    stacks = 0;
                    gainCountdown = getGainIntervalTicks();
                    decayCountdown = decayIntervalTicks;
                    lastLoc = player.getLocation();
                    return;
                }

                Location now = player.getLocation();
                if (lastLoc == null || now.getWorld() != lastLoc.getWorld()) {
                    lastLoc = now.clone();
                    return;
                }

                boolean moving = now.distanceSquared(lastLoc) > MOVE_EPSILON_SQ;
                lastLoc = now.clone();

                if (moving) {
                    if (--gainCountdown <= 0) {
                        if (stacks < getMaxStacks()) {
                            stacks++;
                        }
                        gainCountdown = getGainIntervalTicks();
                    }
                    decayCountdown = decayIntervalTicks;
                } else {
                    gainCountdown = getGainIntervalTicks();
                    if (--decayCountdown <= 0) {
                        if (stacks > 0) {
                            stacks = Math.max(0, stacks - 1);
                        }
                        decayCountdown = decayIntervalTicks;
                    }
                }
            }
        }.runTaskTimer(0, 1);
    }

    private int getGainIntervalTicks() {
        return getGainIntervalTicksAtLevel(getTitleLevel());
    }

    private int getGainIntervalTicksAtLevel(int level) {
        return gainIntervalTicks;
    }

    @Override
    public int getCounter() {
        return stacks;
    }

    private double getGainIntervalSeconds() {
        return getGainIntervalSecondsAtLevel(getTitleLevel());
    }

    private double getGainIntervalSecondsAtLevel(int level) {
        return getGainIntervalTicksAtLevel(level) / 20.0;
    }
}