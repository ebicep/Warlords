package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.player.ingame.instances.InstanceFlags;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Location;
import org.springframework.data.annotation.Transient;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class LegendaryBastion extends AbstractLegendaryWeapon {

    @Transient
    private int auraRadius;

    @Transient
    private float allyDamageReductionPercent;
    @Transient
    private float allyDamageReductionPercentPerLevel;

    @Transient
    private int redirectRatioPercent;

    @Transient
    private float redirectCapPercent;
    @Transient
    private float redirectCapPercentPerLevel;

    @Transient
    private final Set<UUID> auraAttached = ConcurrentHashMap.newKeySet();
    @Transient
    private double redirectUsedThisSecond = 0.0;
    @Transient
    private int capResetTicks = 20;
    @Transient
    private double redirectCapCached = 0.0;

    public LegendaryBastion() {
    }

    public LegendaryBastion(java.util.UUID uuid) {
        super(uuid);
    }

    public LegendaryBastion(AbstractLegendaryWeapon copy) {
        super(copy);
    }

    private float getAllyDrPercent() {
        return allyDamageReductionPercent + allyDamageReductionPercentPerLevel * getTitleLevel();
    }

    private float getRedirectCapPercent() {
        return redirectCapPercent + redirectCapPercentPerLevel * getTitleLevel();
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        auraRadius = getValue("auraRadius", int.class);
        allyDamageReductionPercent = getValue("allyDamageReductionPercent", float.class);
        allyDamageReductionPercentPerLevel = getValue("allyDamageReductionPercentPerLevel", float.class);
        redirectRatioPercent = getValue("redirectRatioPercent", int.class);
        redirectCapPercent = getValue("redirectCapPercent", float.class);
        redirectCapPercentPerLevel = getValue("redirectCapPercentPerLevel", float.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                auraRadius,
                allyDamageReductionPercent + allyDamageReductionPercentPerLevel * titleLevel,
                redirectRatioPercent,
                redirectCapPercent + redirectCapPercentPerLevel * titleLevel
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.BASTION;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);

        player.getCooldownManager().addCooldown(new PermanentCooldown<>(
                "Bastion",
                null,
                LegendaryBastion.class,
                null,
                player,
                CooldownTypes.WEAPON,
                cooldownManager -> {},
                false
        ));

        new GameRunnable(player.getGame()) {
            @Override
            public void run() {
                if (!player.isOnline() || player.isDead()) {
                    redirectUsedThisSecond = 0;
                    capResetTicks = 20;
                    redirectCapCached = 0;
                    auraAttached.clear();
                    return;
                }

                redirectCapCached = player.getMaxHealth() * (getRedirectCapPercent() / 100.0);

                if (--capResetTicks <= 0) {
                    redirectUsedThisSecond = 0;
                    capResetTicks = 20;
                }

                List<WarlordsEntity> teammates = PlayerFilter.playingGame(player.getGame()).stream()
                                                             .filter(wp -> wp != player && wp.isTeammate(player) && !wp.isDead())
                                                             .toList();

                Set<UUID> current = new HashSet<>();
                Location pl = player.getLocation();
                for (WarlordsEntity ally : teammates) {
                    if (ally.getLocation().distanceSquared(pl) <= (auraRadius * auraRadius)) {
                        current.add(ally.getUuid());
                        if (auraAttached.add(ally.getUuid())) {
                            attachAuraToAlly(player, ally);
                        }
                    }
                }

                auraAttached.removeIf(id -> !current.contains(id));
            }
        }.runTaskTimer(0, 1);
    }

    private void attachAuraToAlly(WarlordsEntity owner, WarlordsEntity ally) {
        ally.getCooldownManager().removeCooldownByName("Bastion Ally");
        ally.getCooldownManager().addCooldown(new PermanentCooldown<>(
                "Bastion Ally",
                null,
                LegendaryBastion.class,
                null,
                ally,
                CooldownTypes.WEAPON,
                cooldownManager -> {},
                false
        ).addModifier(Modifier.INCOMING_DAMAGE_BEFORE_INTERVENE, (event, currentDamageValue) -> {
            if (owner.isDead()) {
                return;
            }

            Location ol = owner.getLocation();
            Location al = ally.getLocation();

            if (al.distanceSquared(ol) > (auraRadius * auraRadius)) {
                return;
            }

            float dr = getAllyDrPercent() / 100f;
            float reduced = currentDamageValue.getCalculatedValue() * (1f - dr);
            float prevented = currentDamageValue.getCalculatedValue() - reduced;

            if (prevented > 0) {
                double redirectCapRemain = Math.max(0.0, owner.getMaxHealth() * (getRedirectCapPercent() / 100.0) - redirectUsedThisSecond);
                double toRedirect = Math.min(redirectCapRemain, prevented * (redirectRatioPercent / 100.0));
                if (toRedirect > 0) {
                    if (event.getFlags().contains(InstanceFlags.RECURSIVE)) {
                        return;
                    }
                    owner.addInstance(InstanceBuilder
                            .damage()
                            .cause("Bastion")
                            .source(owner)
                            .min((float) toRedirect)
                            .max((float) toRedirect)
                            .flags(InstanceFlags.RECURSIVE, InstanceFlags.REFLECTIVE_DAMAGE, InstanceFlags.IGNORE_SOURCE_DAMAGE_BOOST)
                    );
                    redirectUsedThisSecond += toRedirect;
                }
            }
            currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), 1f - dr);
                }
        ));
    }
}
