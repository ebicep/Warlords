package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.PassiveCounter;
import com.ebicep.warlords.util.java.NumberFormat;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Sound;
import org.springframework.data.annotation.Transient;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

public class LegendaryStalwart extends AbstractLegendaryWeapon implements PassiveCounter {

    @Transient
    private float damageReductionPerStepPercent;
    @Transient
    private float maxDamageReductionPercent;
    @Transient
    private float lastStandHealthThresholdPercent;
    @Transient
    private float lastStandHealthSetPercent;
    @Transient
    private float lastStandDamageReductionPercent;

    private static final class StalwartSession {
        Instant lastActivated = Instant.EPOCH;
    }

    @Transient
    private int underHealthPercent;
    @Transient
    private int underHealthPercentPerLevel;
    @Transient
    private int everyHealthPercent;
    @Transient
    private float everyHealthPercentDecreasePerLevel;

    @Transient
    private int lastStandDurationSeconds;
    @Transient
    private int cooldownSeconds;

    @Transient
    private StalwartSession session;

    public LegendaryStalwart() {
    }

    public LegendaryStalwart(UUID uuid) {
        super(uuid);
    }

    public LegendaryStalwart(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        underHealthPercent = getValue("underHealthPercent", int.class);
        underHealthPercentPerLevel = getValue("underHealthPercentPerLevel", int.class);
        everyHealthPercent = getValue("everyHealthPercent", int.class);
        everyHealthPercentDecreasePerLevel = getValue("everyHealthPercentDecreasePerLevel", float.class);
        lastStandDurationSeconds = getValue("lastStandDurationSeconds", int.class);
        cooldownSeconds = getValue("cooldownSeconds", int.class);
        damageReductionPerStepPercent = getValue("damageReductionPerStepPercent", float.class);
        maxDamageReductionPercent = getValue("maxDamageReductionPercent", float.class);
        lastStandHealthThresholdPercent = getValue("lastStandHealthThresholdPercent", float.class);
        lastStandHealthSetPercent = getValue("lastStandHealthSetPercent", float.class);
        lastStandDamageReductionPercent = getValue("lastStandDamageReductionPercent", float.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                everyHealthPercent - everyHealthPercentDecreasePerLevel * titleLevel,
                underHealthPercent + underHealthPercentPerLevel * titleLevel,
                damageReductionPerStepPercent,
                maxDamageReductionPercent,
                lastStandHealthThresholdPercent,
                lastStandHealthSetPercent,
                lastStandDamageReductionPercent,
                (float) lastStandDurationSeconds,
                (float) cooldownSeconds
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.STALWART;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);

        this.session = new StalwartSession();
        final StalwartSession session = this.session;

        // 80 - 10 = skip +70% hp = .7
        // 85 - 9.5 = skip +75.5% hp = .75.5
        float upperBoundHP = (getUnderHpCheck() - getEveryHpPercent()) / 100;

        player.getCooldownManager().addCooldown(
                new PermanentCooldown<>(
                        "Stalwart",
                        null,
                        LegendaryStalwart.class,
                        null,
                        player,
                        CooldownTypes.WEAPON,
                        cooldownManager -> {
                        },
                        false
                ).addModifier(Modifier.MODIFY_INCOMING_DAMAGE_AFTER_ALL_MODIFIERS, (event, currentDamageValue, isCrit) -> {
                            if (player.getCurrentHealth() <= player.getMaxHealth() * lastStandHealthThresholdPercent / 100f) {
                                return;
                            }
                            if (player.getCurrentHealth() - currentDamageValue.getCalculatedValue() > 0) {
                                return;
                            }
                            if (Instant.now().isBefore(session.lastActivated)) {
                                return;
                            }
                            session.lastActivated = Instant.now().plus(cooldownSeconds, ChronoUnit.SECONDS);
                            player.setCurrentHealth(player.getMaxBaseHealth() * lastStandHealthSetPercent / 100f);
                            player.getCooldownManager().addCooldown(new RegularCooldown<>(
                                    "Stalwart",
                                    "STALWART",
                                    LegendaryDivine.class,
                                    null,
                                    player,
                                    CooldownTypes.WEAPON,
                                    cooldownManager -> {
                                    },
                                    lastStandDurationSeconds * 20
                            ).addModifier(Modifier.MODIFY_INCOMING_DAMAGE_AFTER_INTERVENE, (e, currentDamageValue2) -> {
                                currentDamageValue2.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Stalwart", 1 - lastStandDamageReductionPercent / 100f);
                                    }
                            ));
                            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1, 2);
                            player.sendMessage(Component.text("Triggered Stalwart! +" + NumberFormat.formatOptionalTenths(lastStandDamageReductionPercent) + "% damage reduction for " + lastStandDurationSeconds + "s.", NamedTextColor.GREEN));
                    currentDamageValue.addModifier(FloatModifiable.ModifierType.OVERRIDING, "Stalwart", 0);
                        }
                ).addModifier(Modifier.MODIFY_INCOMING_DAMAGE_AFTER_INTERVENE, (event, currentDamageValue) -> {
                            if (player.getCurrentHealth() >= player.getMaxHealth() * upperBoundHP) {
                                return;
                            }
                            float currentHpPercent = player.getCurrentHealth() / player.getMaxHealth() * 100;
                            int timesToReduce = (int) ((getUnderHpCheck() - currentHpPercent) / getEveryHpPercent());
                            float reduction = Math.min(timesToReduce * damageReductionPerStepPercent / 100f, maxDamageReductionPercent / 100f);
                    currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), (1 - reduction));
                        }
                )
        );
    }

    private float getEveryHpPercent() {
        return everyHealthPercent - everyHealthPercentDecreasePerLevel * getTitleLevel();
    }

    private int getUnderHpCheck() {
        return underHealthPercent + underHealthPercentPerLevel * getTitleLevel();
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
