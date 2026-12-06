package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.events.player.ingame.WarlordsAbilityTargetEvent;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.List;
import java.util.UUID;
import org.springframework.data.annotation.Transient;

public class LegendaryRevered extends AbstractLegendaryWeapon implements EventTitle {

    @Transient
    private int damageIncreasePercent;
    @Transient
    private float damageIncreasePercentPerLevel;
    @Transient
    private int durationSeconds;
    @Transient
    private float durationSecondsPerLevel;
    private static final String COOLDOWN_NAME = "Revered";
    @Transient
    private List<String> affectedAbilities;

    public LegendaryRevered() {
    }

    public LegendaryRevered(UUID uuid) {
        super(uuid);
    }

    public LegendaryRevered(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        damageIncreasePercent = getValue("damageIncreasePercent", int.class);
        damageIncreasePercentPerLevel = getValue("damageIncreasePercentPerLevel", float.class);
        durationSeconds = getValue("durationSeconds", int.class);
        durationSecondsPerLevel = getValue("durationSecondsPerLevel", float.class);
        affectedAbilities = getListValue("affectedAbilities", String.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                String.join(", ", affectedAbilities),
                damageIncreasePercent + damageIncreasePercentPerLevel * titleLevel,
                durationSeconds + durationSecondsPerLevel * titleLevel
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.REVERED;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);

        player.getGame().registerEvents(new Listener() {
            @EventHandler
            public void onBlueAbilityTarget(WarlordsAbilityTargetEvent event) {
                if (!event.getWarlordsEntity().equals(player)) {
                    return;
                }
                if (!affectedAbilities.contains(event.getAbilityName())) {
                    return;
                }
                resetSelfCooldown(player);
                for (WarlordsEntity target : event.getTargets()) {
                    resetTeammateCooldown(player, target);
                }
            }
        });
    }

    private void resetSelfCooldown(WarlordsPlayer player) {
        player.getCooldownManager().removeCooldownByName(COOLDOWN_NAME);
        player.getCooldownManager().addCooldown(generateCooldown(player));
    }

    private void resetTeammateCooldown(WarlordsPlayer player, WarlordsEntity teammate) {
        teammate.getCooldownManager().removeCooldownByName(COOLDOWN_NAME);
        teammate.getCooldownManager().addCooldown(generateCooldown(player));
    }

    private RegularCooldown<LegendaryRevered> generateCooldown(WarlordsPlayer from) {
        RegularCooldown<LegendaryRevered> cooldown = new RegularCooldown<>(
                COOLDOWN_NAME,
                "REV",
                LegendaryRevered.class,
                null,
                from,
                CooldownTypes.WEAPON,
                cooldownManager -> {
                },
                (int) ((durationSeconds + durationSecondsPerLevel * getTitleLevel()) * 20)
        );
        cooldown.addModifier(Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE, (event, currentDamageValue) -> {
            currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER,
                    getTitleName(),
                    1 + (damageIncreasePercent + damageIncreasePercentPerLevel * getTitleLevel()) / 100f
            );
                }
        );
        return cooldown;
    }
}
