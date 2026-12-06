package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.abilities.internal.AbstractAbility;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.PassiveCounter;
import org.springframework.data.annotation.Transient;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class LegendaryConduit extends AbstractLegendaryWeapon implements PassiveCounter {

    private static final class PairProcState {
        boolean granted;
    }

    @Transient
    private int healThresholdPercent;

    @Transient
    private int energyOnTrigger;
    @Transient
    private int energyOnTriggerPerLevel;

    @Transient
    private int energyOnPairProc;
    @Transient
    private int energyOnPairProcPerLevel;

    @Transient
    private double cooldownReductionOnPairProcSeconds;
    @Transient
    private double cooldownReductionOnPairProcSecondsPerLevel;

    @Transient
    private int linkDurationSeconds;
    @Transient
    private int pairCooldownSeconds;

    @Transient
    private final Map<UUID, Instant> pairIcdUntil = new ConcurrentHashMap<>();

    public LegendaryConduit() {
    }

    public LegendaryConduit(UUID uuid) {
        super(uuid);
    }

    public LegendaryConduit(AbstractLegendaryWeapon copy) {
        super(copy);
    }

    private int getEnergyOnTrigger() {
        return getEnergyOnTriggerAtLevel(getTitleLevel());
    }

    private int getEnergyOnPairProc() {
        return getEnergyOnPairProcAtLevel(getTitleLevel());
    }

    private double getCdrOnPairProcSeconds() {
        return getCdrOnPairProcSecondsAtLevel(getTitleLevel());
    }

    private int getEnergyOnTriggerAtLevel(int level) {
        return energyOnTrigger + energyOnTriggerPerLevel * level;
    }

    private int getEnergyOnPairProcAtLevel(int level) {
        return energyOnPairProc + energyOnPairProcPerLevel * level;
    }

    private double getCdrOnPairProcSecondsAtLevel(int level) {
        return cooldownReductionOnPairProcSeconds + cooldownReductionOnPairProcSecondsPerLevel * level;
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        healThresholdPercent = getValue("healThresholdPercent", int.class);
        energyOnTrigger = getValue("energyOnTrigger", int.class);
        energyOnTriggerPerLevel = getValue("energyOnTriggerPerLevel", int.class);
        energyOnPairProc = getValue("energyOnPairProc", int.class);
        energyOnPairProcPerLevel = getValue("energyOnPairProcPerLevel", int.class);
        cooldownReductionOnPairProcSeconds = getValue("cooldownReductionOnPairProcSeconds", double.class);
        cooldownReductionOnPairProcSecondsPerLevel = getValue("cooldownReductionOnPairProcSecondsPerLevel", double.class);
        linkDurationSeconds = getValue("linkDurationSeconds", int.class);
        pairCooldownSeconds = getValue("pairCooldownSeconds", int.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                healThresholdPercent,
                getEnergyOnTriggerAtLevel(titleLevel),
                (float) linkDurationSeconds,
                getEnergyOnPairProcAtLevel(titleLevel),
                (float) getCdrOnPairProcSecondsAtLevel(titleLevel),
                (float) pairCooldownSeconds
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.CONDUIT;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);

        player.getCooldownManager().addCooldown(new PermanentCooldown<>(
                "Conduit",
                null,
                LegendaryConduit.class,
                null,
                player,
                CooldownTypes.WEAPON,
                cm -> {},
                false
        ).addModifier(Modifier.ON_INCOMING_HEALING, (event, currentHealingValue, isCrit) -> {
                    float threshold = player.getMaxHealth() * (healThresholdPercent / 100f);
                    if (currentHealingValue < threshold) {
                        return;
                    }

                    player.addEnergy(player, "Conduit Title", getEnergyOnTrigger());

                    WarlordsEntity source = event.getSource();
                    if (source instanceof WarlordsPlayer healer && healer != player && healer.isTeammate(player)) {
                        Instant now = Instant.now();
                        Instant until = pairIcdUntil.getOrDefault(healer.getUuid(), Instant.EPOCH);
                        if (!now.isBefore(until)) {
                            pairIcdUntil.put(healer.getUuid(), now.plus(pairCooldownSeconds, ChronoUnit.SECONDS));
                            PairProcState pairProcState = new PairProcState();
                            healer.getCooldownManager().addCooldown(new RegularCooldown<>(
                                    "Conduit Link",
                                    "CONDUIT",
                                    LegendaryConduit.class,
                                    null,
                                    healer,
                                    CooldownTypes.WEAPON,
                                    cm -> {},
                                    linkDurationSeconds * 20
                            ).addModifier(Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE, (e, currentDamageValue) -> {
                                        if (!pairProcState.granted) {
                                            pairProcState.granted = true;
                                            int energy = getEnergyOnPairProc();
                                            float cdr = (float) getCdrOnPairProcSeconds();
                                            healer.addEnergy(player, "Conduit Title", energy);
                                            player.addEnergy(player, "Conduit Title", energy);
                                            healer.getAbilitiesMatching(AbstractAbility.class).forEach(a -> a.subtractCurrentCooldown(cdr));
                                            player.getAbilitiesMatching(AbstractAbility.class).forEach(a -> a.subtractCurrentCooldown(cdr));
                                        }
                                    }
                            ));
                        }
                    }
                }
        ));
    }

    @Override
    public int getCounter() {
        return 0;
    }
}
