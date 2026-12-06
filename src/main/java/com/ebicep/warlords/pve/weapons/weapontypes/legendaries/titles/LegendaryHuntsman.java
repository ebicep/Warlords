package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.events.player.ingame.WarlordsDamageHealingEvent;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.PassiveCounter;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.springframework.data.annotation.Transient;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

public class LegendaryHuntsman extends AbstractLegendaryWeapon implements PassiveCounter {

    @Transient
    private float meleeGuardMaxDamageReductionPercent;

    private static final class HuntsmanSession {
        boolean guardActive = false;
        Instant guardExpireAt = Instant.EPOCH;
        Instant guardNextReadyAt = Instant.EPOCH;
    }

    @Transient
    private int rangedMinDistance;

    @Transient
    private float rangedDamageBonusPercent;
    @Transient
    private float rangedDamageBonusPercentPerLevel;

    @Transient
    private float meleeGuardDamageReductionPercent;
    @Transient
    private float meleeGuardDamageReductionPercentPerLevel;

    @Transient
    private int meleeGuardDurationSeconds;
    @Transient
    private int meleeGuardCooldownSeconds;

    @Transient
    private HuntsmanSession session;

    public LegendaryHuntsman() {
    }

    public LegendaryHuntsman(UUID uuid) {
        super(uuid);
    }

    public LegendaryHuntsman(AbstractLegendaryWeapon copy) {
        super(copy);
    }

    private float getRangedBonusPercent() {
        return rangedDamageBonusPercent + rangedDamageBonusPercentPerLevel * getTitleLevel();
    }

    private float getMeleeGuardDrPercent() {
        return meleeGuardDamageReductionPercent + meleeGuardDamageReductionPercentPerLevel * getTitleLevel();
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        rangedMinDistance = getValue("rangedMinDistance", int.class);
        rangedDamageBonusPercent = getValue("rangedDamageBonusPercent", float.class);
        rangedDamageBonusPercentPerLevel = getValue("rangedDamageBonusPercentPerLevel", float.class);
        meleeGuardDamageReductionPercent = getValue("meleeGuardDamageReductionPercent", float.class);
        meleeGuardDamageReductionPercentPerLevel = getValue("meleeGuardDamageReductionPercentPerLevel", float.class);
        meleeGuardDurationSeconds = getValue("meleeGuardDurationSeconds", int.class);
        meleeGuardCooldownSeconds = getValue("meleeGuardCooldownSeconds", int.class);
        meleeGuardMaxDamageReductionPercent = getValue("meleeGuardMaxDamageReductionPercent", float.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                rangedDamageBonusPercent + rangedDamageBonusPercentPerLevel * titleLevel,
                rangedMinDistance,
                meleeGuardDamageReductionPercent + meleeGuardDamageReductionPercentPerLevel * titleLevel,
                (float) meleeGuardDurationSeconds,
                (float) meleeGuardCooldownSeconds
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.HUNTSMAN;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);

        this.session = new HuntsmanSession();
        final HuntsmanSession session = this.session;

        player.getCooldownManager().addCooldown(new PermanentCooldown<>(
                "Huntsman",
                null,
                LegendaryHuntsman.class,
                null,
                player,
                CooldownTypes.WEAPON,
                cm -> {},
                false
        ).addModifier(Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE, (event, currentDamageValue) -> {
                    if (isTargetFar(player, event, rangedMinDistance)) {
                        currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), (1f + getRangedBonusPercent() / 100f));
                    }

                    if (isMeleeHit(event)) {
                        Instant now = Instant.now();
                        if (!now.isBefore(session.guardNextReadyAt)) {
                            session.guardActive = true;
                            session.guardExpireAt = now.plus(meleeGuardDurationSeconds, ChronoUnit.SECONDS);
                            session.guardNextReadyAt = now.plus(meleeGuardCooldownSeconds, ChronoUnit.SECONDS);

                            player.getCooldownManager().addCooldown(new RegularCooldown<>(
                                    "Huntsman Guard",
                                    "HUNT",
                                    LegendaryHuntsman.class,
                                    null,
                                    player,
                                    CooldownTypes.WEAPON,
                                    cm -> session.guardActive = false,
                                    meleeGuardDurationSeconds * 20
                            ));

                            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1.8f);
                        } else {
                            if (session.guardActive) {
                                session.guardExpireAt = now.plus(meleeGuardDurationSeconds, ChronoUnit.SECONDS);
                                player.getCooldownManager().addCooldown(new RegularCooldown<>(
                                        "Huntsman Guard",
                                        "HUNT",
                                        LegendaryHuntsman.class,
                                        null,
                                        player,
                                        CooldownTypes.WEAPON,
                                        cm -> session.guardActive = false,
                                        meleeGuardDurationSeconds * 20
                                ));
                            }
                        }
                    }
                }
        ).addModifier(Modifier.MODIFY_INCOMING_DAMAGE_AFTER_INTERVENE, (event, currentDamageValue) -> {
                    if (!session.guardActive) {
                        return;
                    }

                    if (Instant.now().isAfter(session.guardExpireAt)) {
                        session.guardActive = false;
                        return;
                    }

                    float dr = getMeleeGuardDrPercent() / 100f;
                    dr = Math.min(dr, meleeGuardMaxDamageReductionPercent / 100f);
            currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), (1f - dr));
                }
        ));
    }

    private boolean isTargetFar(WarlordsPlayer attacker, WarlordsDamageHealingEvent event, int minBlocks) {
        try {
            Location a = attacker.getLocation();
            Location t = event.getWarlordsEntity().getLocation();
            if (!a.getWorld().equals(t.getWorld())) {
                return false;
            }
            return a.distanceSquared(t) >= (minBlocks * minBlocks);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private boolean isMeleeHit(WarlordsDamageHealingEvent event) {
        try {
            if (event.getAbility() == null) {
                return true;
            }
            String ability = String.valueOf(event.getCause());
            return ability.equalsIgnoreCase("melee") || ability.equalsIgnoreCase("Melee");
        } catch (Throwable ignored) {
        }
        return false;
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
        Instant now = Instant.now();
        int icd = now.isBefore(session.guardNextReadyAt) ? (int) ChronoUnit.SECONDS.between(now, session.guardNextReadyAt) : 0;
        int activeLeft = session.guardActive && now.isBefore(session.guardExpireAt)
                         ? (int) ChronoUnit.SECONDS.between(now, session.guardExpireAt) : 0;
        return Math.max(icd, activeLeft);
    }
}
