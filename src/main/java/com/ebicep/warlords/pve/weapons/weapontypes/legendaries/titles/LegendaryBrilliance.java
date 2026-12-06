package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.PassiveCounter;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Sound;
import org.springframework.data.annotation.Transient;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

public class LegendaryBrilliance extends AbstractLegendaryWeapon implements PassiveCounter, EventTitle {

    @Transient
    private int durationTicks;

    private static final class BrillianceSession {
        Instant lastActivated = Instant.EPOCH;
    }

    @Transient
    private int healthThresholdPercent;
    @Transient
    private float healthThresholdPercentPerLevel;
    @Transient
    private int healingBoostPercent;
    @Transient
    private float healingBoostPercentPerLevel;
    @Transient
    private int cooldownSeconds;

    @Transient
    private BrillianceSession session;

    public LegendaryBrilliance() {
    }

    public LegendaryBrilliance(UUID uuid) {
        super(uuid);
    }

    public LegendaryBrilliance(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        healthThresholdPercent = getValue("healthThresholdPercent", int.class);
        healthThresholdPercentPerLevel = getValue("healthThresholdPercentPerLevel", float.class);
        healingBoostPercent = getValue("healingBoostPercent", int.class);
        healingBoostPercentPerLevel = getValue("healingBoostPercentPerLevel", float.class);
        cooldownSeconds = getValue("cooldownSeconds", int.class);
        durationTicks = getValue("durationTicks", int.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                healthThresholdPercent + healthThresholdPercentPerLevel * titleLevel,
                healingBoostPercent + healingBoostPercentPerLevel * titleLevel,
                durationTicks,
                (float) cooldownSeconds
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.BRILLIANCE;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);

        this.session = new BrillianceSession();
        final BrillianceSession session = this.session;

        float healBoost = 1 + (healingBoostPercent + healingBoostPercentPerLevel * getTitleLevel()) / 100f;
        float healthThreshold = (healthThresholdPercent + healthThresholdPercentPerLevel * getTitleLevel()) / 100f;
        // using runnable not on dmg event bc player can have <30% hp without taking dmg after cooldown is refreshed
        new GameRunnable(player.getGame()) {

            @Override
            public void run() {
                if (Instant.now().isBefore(session.lastActivated)) {
                    return;
                }
                if (player.getCurrentHealth() < player.getMaxHealth() * healthThreshold) {
                    giveHealingBoostCooldown();
                }
            }

            private void giveHealingBoostCooldown() {
                session.lastActivated = Instant.now().plus(cooldownSeconds, ChronoUnit.SECONDS);
                player.getCooldownManager().addCooldown(new RegularCooldown<>(
                        getTitleName(),
                        "BRILL",
                        LegendaryBrilliance.class,
                        null,
                        player,
                        CooldownTypes.WEAPON,
                        cooldownManager -> {
                        },
                        durationTicks
                ).addModifier(Modifier.MODIFY_INCOMING_HEALING, (event, currentHealValue) -> {
                    currentHealValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), healBoost);
                        }
                ).addModifier(Modifier.MODIFY_OUTGOING_HEALING, (event, currentHealValue) -> {
                    currentHealValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), healBoost);
                        }
                ));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1, 2);
            }
        }.runTaskTimer(200, 20);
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
