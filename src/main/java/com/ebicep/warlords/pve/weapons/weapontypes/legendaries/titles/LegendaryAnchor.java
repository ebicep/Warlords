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

public class LegendaryAnchor extends AbstractLegendaryWeapon implements PassiveCounter {

    @Transient
    private int stationaryStartTicks;
    @Transient
    private int fortifyGainIntervalTicks;

    @Transient
    private float damageReductionPerStackPercent;
    @Transient
    private float damageReductionPerStackPercentPerLevel;

    @Transient
    private int knockbackResistancePerStackPercent;

    @Transient
    private int maxStacks;

    @Transient
    private int healPerStackPercent;

    public static final double MOVE_EPSILON_SQ = 0.01;

    @Transient
    private int stacks = 0;
    @Transient
    private int stationaryTicks = 0;
    @Transient
    private int gainCountdown;
    @Transient
    private Location lastLoc = null;
    @Transient
    private boolean wasStationary = false;

    public LegendaryAnchor() {
    }

    public LegendaryAnchor(UUID uuid) {
        super(uuid);
    }

    public LegendaryAnchor(AbstractLegendaryWeapon copy) {
        super(copy);
    }

    private float getDrPerStack() {
        return damageReductionPerStackPercent + damageReductionPerStackPercentPerLevel * getTitleLevel();
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        stationaryStartTicks = getValue("stationaryStartTicks", int.class);
        fortifyGainIntervalTicks = getValue("fortifyGainIntervalTicks", int.class);
        damageReductionPerStackPercent = getValue("damageReductionPerStackPercent", float.class);
        damageReductionPerStackPercentPerLevel = getValue("damageReductionPerStackPercentPerLevel", float.class);
        knockbackResistancePerStackPercent = getValue("knockbackResistancePerStackPercent", int.class);
        maxStacks = getValue("maxStacks", int.class);
        healPerStackPercent = getValue("healPerStackPercent", int.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                stationaryStartTicks,
                fortifyGainIntervalTicks,
                damageReductionPerStackPercent + damageReductionPerStackPercentPerLevel * titleLevel,
                knockbackResistancePerStackPercent,
                maxStacks,
                healPerStackPercent
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.ANCHOR;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);
        lastLoc = null;
        gainCountdown = fortifyGainIntervalTicks;

        player.getCooldownManager().addCooldown(new PermanentCooldown<>(
                "Anchor",
                null,
                LegendaryAnchor.class,
                null,
                player,
                CooldownTypes.WEAPON,
                cm -> {},
                false
        ).addModifier(Modifier.MODIFY_INCOMING_DAMAGE_AFTER_INTERVENE, (event, currentDamageValue) -> {
                    float dr = (stacks * getDrPerStack()) / 100f;
            currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), (1f - dr));
                }
        ));

        new GameRunnable(player.getGame()) {
            @Override
            public void run() {
                if (!player.isOnline() || player.isDead()) {
                    stacks = 0;
                    stationaryTicks = 0;
                    gainCountdown = fortifyGainIntervalTicks;
                    lastLoc = player.getLocation();
                    wasStationary = false;
                    return;
                }

                Location now = player.getLocation();
                if (lastLoc == null || now.getWorld() != lastLoc.getWorld()) {
                    lastLoc = now.clone();
                    return;
                }

                boolean moving = now.distanceSquared(lastLoc) > MOVE_EPSILON_SQ;
                lastLoc = now.clone();

                if (!moving) {
                    stationaryTicks = Math.min(stationaryTicks + 1, Integer.MAX_VALUE);
                    if (stationaryTicks >= stationaryStartTicks) {
                        if (--gainCountdown <= 0) {
                            if (stacks < getMaxStacks()) {
                                stacks++;
                                player.addKnockbackModifier(player, "Legendary Anchor", -getCurrentKnockbackResistancePercent(), 100000);
                            }
                            gainCountdown = fortifyGainIntervalTicks;
                        }
                    } else {
                        gainCountdown = fortifyGainIntervalTicks;
                    }
                } else {
                    if (wasStationary && stacks > 0) {
                        float heal = player.getMaxHealth() * (healPerStackPercent / 100f) * stacks;
                        player.addInstance(com.ebicep.warlords.player.ingame.instances.InstanceBuilder
                                .healing()
                                .cause("Anchor")
                                .source(player)
                                .value(heal)
                        );
                    }
                    player.getKnockback().removeNegativeModifiers();
                    stacks = 0;
                    stationaryTicks = 0;
                    gainCountdown = fortifyGainIntervalTicks;
                }

                wasStationary = !moving;
            }
        }.runTaskTimer(0, 1);
    }

    private int getMaxStacks() {
        return getMaxStacksAtLevel(getTitleLevel());
    }

    public float getCurrentKnockbackResistancePercent() {
        return Math.min(100f, stacks * knockbackResistancePerStackPercent);
    }

    private int getMaxStacksAtLevel(int level) {
        return maxStacks;
    }

    @Override
    public int getCounter() {
        return stacks;
    }
}