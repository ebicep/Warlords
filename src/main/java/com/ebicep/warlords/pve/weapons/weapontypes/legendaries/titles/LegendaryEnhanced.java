package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.events.player.ingame.WarlordsAbilityTargetEvent;
import com.ebicep.warlords.events.player.ingame.WarlordsAddCooldownEvent;
import com.ebicep.warlords.events.player.ingame.WarlordsAddSpeedModifierEvent;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsNPC;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.AbstractCooldown;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.motionsystem.MotionModifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.*;
import org.springframework.data.annotation.Transient;

public class LegendaryEnhanced extends AbstractLegendaryWeapon {

    @Transient
    private int durationIncreaseTicks;
    @Transient
    private int durationIncreaseTicksPerLevel;
    @Transient
    private List<String> affectedDebuffs;

    public LegendaryEnhanced() {
    }

    public LegendaryEnhanced(UUID uuid) {
        super(uuid);
    }

    public LegendaryEnhanced(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);

        player.getGame().registerEvents(new Listener() {

            @EventHandler
            public void onCooldownAdd(WarlordsAddCooldownEvent event) {
                WarlordsEntity eventPlayer = event.getWarlordsEntity();
                if (!(eventPlayer instanceof WarlordsNPC)) {
                    return;
                }
                if (eventPlayer.isTeammate(player)) {
                    return;
                }
                AbstractCooldown<?> cooldown = event.getAbstractCooldown();
                if (!Objects.equals(cooldown.getFrom(), player)) {
                    return;
                }
                if (!(cooldown instanceof RegularCooldown<?> regularCooldown)) {
                    return;
                }
                if (regularCooldown.isEnhanced()) {
                    return;
                }
                if (affectedDebuffs.contains(cooldown.getActionBarName())) {
                    regularCooldown.setEnhanced(true);
                    regularCooldown.setTicksLeft(regularCooldown.getTicksLeft() + durationIncreaseTicks + durationIncreaseTicksPerLevel * getTitleLevel());
                }
            }

            @EventHandler
            public void onSpeedModify(WarlordsAddSpeedModifierEvent event) {
                WarlordsEntity eventPlayer = event.getWarlordsEntity();
                MotionModifier modifier = event.getMotionModifier();
                if (eventPlayer instanceof WarlordsNPC) {
                    return;
                }
                if (!eventPlayer.isTeammate(player)) {
                    return;
                }
                if (modifier.getModifier() < 0) {
                    return;
                }
                if (event.isEnhanced()) {
                    return;
                }
                event.setEnhanced(true);
                modifier.setTicksLeft(modifier.getTicksLeft() + durationIncreaseTicks + durationIncreaseTicksPerLevel * getTitleLevel());
            }

            @EventHandler
            public void onBlueAbilityTarget(WarlordsAbilityTargetEvent.WarlordsBlueAbilityTargetEvent event) {
                if (!event.getWarlordsEntity().equals(player)) {
                    return;
                }
                HashSet<WarlordsEntity> warlordsEntities = new HashSet<>(event.getTargets());
                warlordsEntities.add(player);
                warlordsEntities.stream()
                                .filter(warlordsEntity -> warlordsEntity.isTeammate(player))
                                .forEach(warlordsEntity -> {
                                    Collection<AbstractCooldown<?>> abstractCooldowns = warlordsEntity.getCooldownManager().getCooldowns();
                                    abstractCooldowns.stream()
                                                     .filter(abstractCooldown -> abstractCooldown.getCooldownType() == CooldownTypes.ABILITY)
                                                     .filter(RegularCooldown.class::isInstance)
                                                     .map(RegularCooldown.class::cast)
                                                     .filter(regularCooldown -> !regularCooldown.isEnhanced())
                                                     .forEachOrdered(regularCooldown -> {
                                                         if (regularCooldown.getTicksLeft() <= 0) {
                                                             return;
                                                         }
                                                         regularCooldown.setEnhanced(true);
                                                         regularCooldown.setTicksLeft(regularCooldown.getTicksLeft() + durationIncreaseTicks + durationIncreaseTicksPerLevel * getTitleLevel());
                                                     });
                                });
            }
        });
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        durationIncreaseTicks = getValue("durationIncreaseTicks", int.class);
        durationIncreaseTicksPerLevel = getValue("durationIncreaseTicksPerLevel", int.class);
        affectedDebuffs = getListValue("affectedDebuffs", String.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                (durationIncreaseTicks + durationIncreaseTicksPerLevel * titleLevel) / 20f,
                (durationIncreaseTicks + durationIncreaseTicksPerLevel * titleLevel) / 20f
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.ENHANCED;
    }
}
