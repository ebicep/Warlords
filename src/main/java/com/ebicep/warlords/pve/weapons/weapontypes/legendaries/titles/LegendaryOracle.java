package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.abilities.internal.AbstractAbility;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.player.ingame.instances.InstanceFlags;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.PassiveCounter;
import com.ebicep.warlords.util.warlords.GameRunnable;
import org.springframework.data.annotation.Transient;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class LegendaryOracle extends AbstractLegendaryWeapon implements PassiveCounter {

    @Transient
    private int maxClarity;
    @Transient
    private int maxClarityPerLevel;
    @Transient
    private int healPerStackPercent;
    @Transient
    private float cooldownReductionPerStackSeconds;
    @Transient
    private float cooldownReductionPerStackSecondsPerLevel;

    @Transient
    private int clarity = 0;
    @Transient
    private Instant lastDamagedAt = Instant.EPOCH;

    public LegendaryOracle() {
    }

    public LegendaryOracle(UUID uuid) {
        super(uuid);
    }

    public LegendaryOracle(AbstractLegendaryWeapon copy) {
        super(copy);
    }

    private int getMaxClarity() {
        return getMaxClarityAtLevel(getTitleLevel());
    }

    private double getCdrPerStackSeconds() {
        return getCdrPerStackSecondsAtLevel(getTitleLevel());
    }

    private int getMaxClarityAtLevel(int level) {
        return maxClarity + maxClarityPerLevel * level;
    }

    private double getCdrPerStackSecondsAtLevel(int level) {
        return cooldownReductionPerStackSeconds + cooldownReductionPerStackSecondsPerLevel * level;
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        maxClarity = getValue("maxClarity", int.class);
        maxClarityPerLevel = getValue("maxClarityPerLevel", int.class);
        healPerStackPercent = getValue("healPerStackPercent", int.class);
        cooldownReductionPerStackSeconds = getValue("cooldownReductionPerStackSeconds", float.class);
        cooldownReductionPerStackSecondsPerLevel = getValue("cooldownReductionPerStackSecondsPerLevel", float.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                getMaxClarityAtLevel(titleLevel),
                healPerStackPercent,
                (float) getCdrPerStackSecondsAtLevel(titleLevel)
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.ORACLE;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);

        player.getCooldownManager().addCooldown(new PermanentCooldown<>(
                "Oracle",
                null,
                LegendaryOracle.class,
                null,
                player,
                CooldownTypes.WEAPON,
                cm -> {},
                false
        ).addModifier(
                Modifier.MODIFY_INCOMING_DAMAGE_AFTER_INTERVENE,
                (event, currentDamageValue) -> {
                    if (currentDamageValue.getCalculatedValue() > 0) {
                        lastDamagedAt = Instant.now();
                    }
                }
        ).addModifier(
                Modifier.ON_OUTGOING_DAMAGE,
                (event, currentDamageValue, isCrit) -> {
                    if (event.getFlags().contains(InstanceFlags.REFLECTIVE_DAMAGE) || event.getFlags().contains(InstanceFlags.RECURSIVE)) {
                        return;
                    }
                    if (event.getCause().isEmpty()) {
                        return;
                    }
                    if (clarity <= 0) {
                        return;
                    }
                    int stacks = clarity;
                    clarity = 0;

                    float heal = player.getMaxHealth() * (healPerStackPercent / 100f) * stacks;
                    player.addInstance(InstanceBuilder
                            .healing()
                            .cause("Oracle")
                            .source(player)
                            .value(heal)
                    );

                    float cdr = (float) (stacks * getCdrPerStackSeconds());
                    player.getAbilitiesMatching(AbstractAbility.class).forEach(a -> a.subtractCurrentCooldown(cdr));
                }
        ));

        new GameRunnable(player.getGame()) {
            @Override
            public void run() {
                if (!player.isOnline() || player.isDead()) {
                    clarity = 0;
                    lastDamagedAt = Instant.now();
                    return;
                }
                if (Instant.now().minusSeconds(1).isAfter(lastDamagedAt)) {
                    if (clarity < getMaxClarity()) {
                        clarity++;
                    }
                    lastDamagedAt = Instant.now();
                }
            }
        }.runTaskTimer(0, 20);
    }

    @Override
    public int getCounter() {
        return clarity;
    }
}
