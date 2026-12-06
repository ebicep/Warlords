package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.events.player.ingame.WarlordsAddCooldownEvent;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownUtils;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.PassiveCounter;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.springframework.data.annotation.Transient;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

public class LegendaryEgoism extends AbstractLegendaryWeapon implements PassiveCounter, EventTitle {

    @Transient
    private int cooldownSeconds;

    private static final class EgoismSession {
        Instant lastActivated = Instant.EPOCH;
    }

    @Transient
    private int debuffImmunityDurationSeconds;
    @Transient
    private int debuffImmunityDurationSecondsPerLevel;
    @Transient
    private int healthRestorePercent;
    @Transient
    private int healthRestorePercentPerLevel;

    @Transient
    private EgoismSession session;

    public LegendaryEgoism() {
    }

    public LegendaryEgoism(UUID uuid) {
        super(uuid);
    }

    public LegendaryEgoism(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);

        int debuffImmunityTickDuration = (debuffImmunityDurationSeconds + debuffImmunityDurationSecondsPerLevel * getTitleLevel()) * 20;
        this.session = new EgoismSession();
        final EgoismSession session = this.session;
        pveOption.getGame().registerEvents(new Listener() {
            @EventHandler
            public void onCooldownAdd(WarlordsAddCooldownEvent event) {
                if (!event.getWarlordsEntity().equals(player)) {
                    return;
                }
                if (event.getAbstractCooldown().getCooldownType() != CooldownTypes.LOW_LEVEL_DEBUFF) {
                    return;
                }
                if (Instant.now().isBefore(session.lastActivated)) {
                    return;
                }
                session.lastActivated = Instant.now().plus(cooldownSeconds, ChronoUnit.SECONDS);
                event.setCancelled(true);
                player.getCooldownManager().addCooldown(new RegularCooldown<>(
                        getTitleName(),
                        null,
                        LegendaryEgoism.class,
                        null,
                        player,
                        CooldownTypes.WEAPON,
                        cooldownManager -> {
                        },
                        debuffImmunityTickDuration,
                        Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                            player.getSpeed().removeNegativeModifiers();
                        })
                ) {
                    @Override
                    protected Listener getListener() {
                        return CooldownUtils.getFullDebuffImmunityListener(player);
                    }
                });
                float healthRestore = player.getMaxHealth() * (healthRestorePercent + healthRestorePercentPerLevel * getTitleLevel()) / 100;
                player.addInstance(InstanceBuilder
                        .healing()
                        .cause(getTitleName())
                        .source(player)
                        .value(healthRestore)
                );
            }
        });
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        debuffImmunityDurationSeconds = getValue("debuffImmunityDurationSeconds", int.class);
        debuffImmunityDurationSecondsPerLevel = getValue("debuffImmunityDurationSecondsPerLevel", int.class);
        healthRestorePercent = getValue("healthRestorePercent", int.class);
        healthRestorePercentPerLevel = getValue("healthRestorePercentPerLevel", int.class);
        cooldownSeconds = getValue("cooldownSeconds", int.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                debuffImmunityDurationSeconds + debuffImmunityDurationSecondsPerLevel * titleLevel,
                healthRestorePercent + healthRestorePercentPerLevel * titleLevel,
                (float) cooldownSeconds
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.EGOISM;
    }

    @Override
    public void cleanup() {
        this.session = null;
        super.cleanup();
    }

    @Override
    public int getCounter() {
        if (session == null) {
            return 0;
        }
        if (Instant.now().isBefore(session.lastActivated)) {
            return (int) ChronoUnit.SECONDS.between(Instant.now(), session.lastActivated);
        }
        return 0;
    }
}
