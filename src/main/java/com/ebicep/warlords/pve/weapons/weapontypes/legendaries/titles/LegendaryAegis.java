package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.PassiveCounter;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Sound;
import org.springframework.data.annotation.Transient;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

public class LegendaryAegis extends AbstractLegendaryWeapon implements PassiveCounter {

    private static final class AegisSession {
        float barrierPool = 0f;
        Instant barrierExpireAt = Instant.EPOCH;
        Instant pulseReadyAt = Instant.EPOCH;
    }

    @Transient
    private float overhealConvertPercent;
    @Transient
    private float overhealConvertPercentPerLevel;

    @Transient
    private float barrierCapPercent;
    @Transient
    private float barrierCapPercentPerLevel;

    @Transient
    private int damageBonusWhileBarrierPercent;

    @Transient
    private int pulseHealPercent;
    @Transient
    private int pulseRadius;
    @Transient
    private int pulseSlowDurationTicks;
    @Transient
    private int pulseSlowPercent;

    @Transient
    private int barrierTimeoutSeconds;
    @Transient
    private int pulseCooldownSeconds;
    @Transient
    private AegisSession session;

    public LegendaryAegis() {
    }

    public LegendaryAegis(UUID uuid) {
        super(uuid);
    }

    public LegendaryAegis(AbstractLegendaryWeapon copy) {
        super(copy);
    }

    private float getOverhealConvertPercent() {
        return overhealConvertPercent + overhealConvertPercentPerLevel * getTitleLevel();
    }

    private float getBarrierCapPercent() {
        return barrierCapPercent + barrierCapPercentPerLevel * getTitleLevel();
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        overhealConvertPercent = getValue("overhealConvertPercent", float.class);
        overhealConvertPercentPerLevel = getValue("overhealConvertPercentPerLevel", float.class);
        barrierCapPercent = getValue("barrierCapPercent", float.class);
        barrierCapPercentPerLevel = getValue("barrierCapPercentPerLevel", float.class);
        damageBonusWhileBarrierPercent = getValue("damageBonusWhileBarrierPercent", int.class);
        pulseHealPercent = getValue("pulseHealPercent", int.class);
        pulseRadius = getValue("pulseRadius", int.class);
        pulseSlowDurationTicks = getValue("pulseSlowDurationTicks", int.class);
        pulseSlowPercent = getValue("pulseSlowPercent", int.class);
        barrierTimeoutSeconds = getValue("barrierTimeoutSeconds", int.class);
        pulseCooldownSeconds = getValue("pulseCooldownSeconds", int.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                overhealConvertPercent + overhealConvertPercentPerLevel * titleLevel,
                barrierCapPercent + barrierCapPercentPerLevel * titleLevel,
                damageBonusWhileBarrierPercent,
                pulseHealPercent,
                pulseSlowPercent,
                pulseSlowDurationTicks,
                (float) pulseCooldownSeconds
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.AEGIS;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);

        this.session = new AegisSession();
        final AegisSession session = this.session;

        player.getCooldownManager().addCooldown(new PermanentCooldown<>(
                "Aegis",
                null,
                LegendaryAegis.class,
                null,
                player,
                CooldownTypes.WEAPON,
                cm -> {},
                false
        ).addModifier(Modifier.MODIFY_INCOMING_HEALING, (event, currentHealValue) -> {
                    // replace with actual Shield class
                    float max = player.getMaxHealth();
                    float cur = player.getCurrentHealth();
                    float potential = cur + currentHealValue.getCalculatedValue();
                    if (potential > max) {
                        float overheal = potential - max;
                        float gained = overheal * (getOverhealConvertPercent() / 100f);
                        float cap = max * (getBarrierCapPercent() / 100f);
                        session.barrierPool = Math.min(cap, session.barrierPool + gained);
                        session.barrierExpireAt = Instant.now().plus(barrierTimeoutSeconds, ChronoUnit.SECONDS);
                        player.playSound(player.getLocation(), Sound.ITEM_SHIELD_BLOCK, 1, 1.4f);
                    }
                }
        ).addModifier(Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE, (event, currentDamageValue) -> {
            if (barrierActive(session)) {
                currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), 1f + damageBonusWhileBarrierPercent / 100f);
            }
        }).addModifier(Modifier.MODIFY_INCOMING_DAMAGE_AFTER_INTERVENE, (event, currentDamageValue) -> {
            if (!barrierActive(session)) {
                return;
            }
            // replace with actual Shield class
            float absorb = Math.min(session.barrierPool, currentDamageValue.getCalculatedValue());
            session.barrierPool -= absorb;
            if (session.barrierPool <= 0f) {
                tryTriggerPulse(player, session);
            }
            currentDamageValue.addModifier(FloatModifiable.ModifierType.ADDITIVE, getTitleName(), -absorb);
        }));
        new GameRunnable(player.getGame()) {
            @Override
            public void run() {
                if (!player.isOnline() || player.isDead()) {
                    session.barrierPool = 0f;
                    return;
                }
                if (session.barrierPool > 0f && Instant.now().isAfter(session.barrierExpireAt)) {
                    session.barrierPool = 0f;
                    tryTriggerPulse(player, session);
                }
            }
        }.runTaskTimer(0, 10);
    }

    private boolean barrierActive(AegisSession session) {
        return session.barrierPool > 0f && Instant.now().isBefore(session.barrierExpireAt);
    }

    private void tryTriggerPulse(WarlordsPlayer player, AegisSession session) {
        Instant now = Instant.now();
        if (now.isBefore(session.pulseReadyAt)) {
            return;
        }
        session.pulseReadyAt = now.plus(pulseCooldownSeconds, ChronoUnit.SECONDS);

        float selfMax = player.getMaxHealth();
        float healValue = selfMax * (pulseHealPercent / 100f);

        for (WarlordsEntity ally : PlayerFilter
                .entitiesAround(player, pulseRadius, pulseRadius, pulseRadius)
                .aliveTeammatesOfExcludingSelf(player)
        ) {
            ally.addInstance(InstanceBuilder
                    .healing()
                    .cause("Aegis Pulse")
                    .source(player)
                    .value(healValue)
            );
        }

        for (WarlordsEntity enemy : PlayerFilter
                .entitiesAround(player, pulseRadius, pulseRadius, pulseRadius)
                .aliveEnemiesOf(player)
        ) {
            enemy.addSpeedModifier(player, "Aegis Weapon", pulseSlowPercent, pulseSlowDurationTicks);
        }

        player.playSound(player.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 2, 1.6f);
    }

    @Override
    public void cleanup() {
        this.session = null;
        super.cleanup();
    }

    @Override
    public int getCounter() {
        if (warlordsPlayer == null || session == null) {
            return 0;
        }
        if (barrierActive(session)) {
            float cap = getBarrierCapPercent() / 100f * warlordsPlayer.getMaxHealth();
            return cap <= 0 ? 0 : (int) Math.ceil((session.barrierPool / cap) * 100f);
        }
        Instant now = Instant.now();
        return now.isBefore(session.pulseReadyAt) ? (int) ChronoUnit.SECONDS.between(now, session.pulseReadyAt) : 0;
    }
}