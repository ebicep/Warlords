package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.events.player.ingame.WarlordsDamageHealingFinalEvent;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.player.ingame.instances.InstanceFlags;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.springframework.data.annotation.Transient;

import java.util.*;

public class LegendaryEverlasting extends AbstractLegendaryWeapon implements Listener, LibraryArchivesTitle {

    @Transient
    private float healPercent;
    @Transient
    private int maxStacks;

    @Transient
    private int damageReductionPercent;
    @Transient
    private float damageReductionPercentPerLevel;
    @Transient
    private int durationSeconds;
    @Transient
    private int durationSecondsPerLevel;

    @Transient
    private RegularCooldown<LegendaryEverlasting> cooldown = null;
    @Transient
    private int stacks = 0;

    public LegendaryEverlasting() {
    }

    public LegendaryEverlasting(UUID uuid) {
        super(uuid);
    }

    public LegendaryEverlasting(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    public void cleanup() {
        super.cleanup();
        cooldown = null;
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        damageReductionPercent = getValue("damageReductionPercent", int.class);
        damageReductionPercentPerLevel = getValue("damageReductionPercentPerLevel", float.class);
        durationSeconds = getValue("durationSeconds", int.class);
        durationSecondsPerLevel = getValue("durationSecondsPerLevel", int.class);
        healPercent = getValue("healPercent", float.class);
        maxStacks = getValue("maxStacks", int.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                healPercent,
                damageReductionPercent + damageReductionPercentPerLevel * titleLevel,
                durationSeconds + durationSecondsPerLevel * titleLevel,
                maxStacks
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.EVERLASTING;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);
        cooldown = null;
        stacks = 0;
    }

    @EventHandler
    public void onFinalDamageHeal(WarlordsDamageHealingFinalEvent event) {
        WarlordsEntity attacker = event.getSource();
        String ability = event.getCause();
        if (event.isHealingInstance()) {
            return;
        }
        if (!ability.isEmpty()) {
            return;
        }
        if (!event.isCrit()) {
            return;
        }
        if (!Objects.equals(attacker, warlordsPlayer)) {
            return;
        }
        if (event.getInstanceFlags().contains(InstanceFlags.RECURSIVE)) {
            return;
        }
        float healing = warlordsPlayer.getMaxBaseHealth() * healPercent / 100f;
        warlordsPlayer.addInstance(InstanceBuilder
                .healing()
                .cause(getTitleName())
                .source(warlordsPlayer)
                .value(healing)
        );
        if (stacks < maxStacks) {
            stacks++;
        }
        if (cooldown == null) {
            float reduction = (damageReductionPercent + damageReductionPercentPerLevel * getTitleLevel()) / 100;
            RegularCooldown<LegendaryEverlasting> cd = new RegularCooldown<>(
                    getTitleName() + " 1",
                    "EVER 1",
                    LegendaryEverlasting.class,
                    null,
                    warlordsPlayer,
                    CooldownTypes.WEAPON,
                    cooldownManager -> {
                    },
                    cooldownManager -> {
                        cooldown = null;
                        stacks = 0;
                    },
                    (durationSeconds + durationSecondsPerLevel * getTitleLevel()) * 20
            );
            cd.addModifier(Modifier.INCOMING_DAMAGE_BEFORE_INTERVENE, (e, currentDamageValue) -> {
                currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), (1 - stacks * reduction));
                    }
            );
            warlordsPlayer.getCooldownManager().addCooldown(cooldown = cd);
        } else {
            cooldown.setTicksLeft((durationSeconds + durationSecondsPerLevel * getTitleLevel()) * 20);
            cooldown.setName(getTitleName() + " " + stacks);
            cooldown.setNameAbbreviation("EVER " + stacks);
        }
    }
}
