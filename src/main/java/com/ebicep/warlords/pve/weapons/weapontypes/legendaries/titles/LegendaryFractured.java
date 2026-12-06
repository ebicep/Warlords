package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.events.player.ingame.WarlordsDamageHealingEvent;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.MobHologram;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsNPC;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceFlags;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Sound;
import org.springframework.data.annotation.Transient;

import java.util.*;

public class LegendaryFractured extends AbstractLegendaryWeapon implements LibraryArchivesTitle {

    @Transient
    private float critChanceBonusPerStack;
    @Transient
    private float critChanceBonusPerStackPerLevel;
    @Transient
    private float critMultiplierBonusPerStack;
    @Transient
    private float critMultiplierBonusPerStackPerLevel;
    @Transient
    private int maxStacks;
    @Transient
    private int stackDurationSeconds;

    @Transient
    private final Map<UUID, FracturedData> fracturedTargets = new HashMap<>();

    public LegendaryFractured() {
    }

    public LegendaryFractured(UUID uuid) {
        super(uuid);
    }

    public LegendaryFractured(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        critChanceBonusPerStack = getValue("critChanceBonusPerStack", float.class);
        critChanceBonusPerStackPerLevel = getValue("critChanceBonusPerStackPerLevel", float.class);
        critMultiplierBonusPerStack = getValue("critMultiplierBonusPerStack", float.class);
        critMultiplierBonusPerStackPerLevel = getValue("critMultiplierBonusPerStackPerLevel", float.class);
        maxStacks = getValue("maxStacks", int.class);
        stackDurationSeconds = getValue("stackDurationSeconds", int.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                (float) stackDurationSeconds,
                maxStacks,
                critChanceBonusPerStack + critChanceBonusPerStackPerLevel * titleLevel,
                critMultiplierBonusPerStack + critMultiplierBonusPerStackPerLevel * titleLevel
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.FRACTURED;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);
        fracturedTargets.clear();

        player.getCooldownManager().addCooldown(new PermanentCooldown<>(
                        getTitleName(),
                        null,
                        LegendaryFractured.class,
                        null,
                        player,
                        CooldownTypes.WEAPON,
                        cooldownManager -> fracturedTargets.clear(),
                        false,
                        (cooldown, ticksElapsed) -> tickFracturedTargets()
                ).addModifier(
                        Modifier.MODIFY_OUTGOING_CRIT_CHANCE,
                        (event, currentCritChance) -> applyFracturedCritBonus(player, event, currentCritChance, getCritChanceBonusPerStack())
                ).addModifier(
                        Modifier.MODIFY_OUTGOING_CRIT_MULTIPLIER,
                        (event, currentCritMultiplier) -> applyFracturedCritBonus(player, event, currentCritMultiplier, getCritMultiplierBonusPerStack())
                ).addModifier(
                        Modifier.ON_OUTGOING_DAMAGE,
                        (event, currentDamageValue, isCrit) -> {
                            if (!isValidFracturedEvent(player, event)) {
                                return;
                            }
                            if (!isCrit) {
                                return;
                            }
                            if (currentDamageValue <= 0) {
                                return;
                            }

                            WarlordsEntity target = event.getWarlordsEntity();
                            FracturedData fracturedData = fracturedTargets.computeIfAbsent(target.getUuid(), uuid -> new FracturedData(target));
                            fracturedData.addStack();
                            fracturedData.updateHologram();

                            player.playSound(target.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_HIT, 1, 1.4f);
                        })
        );
    }

    @Override
    public void cleanup() {
        fracturedTargets.values().forEach(FracturedData::removeHologram);
        fracturedTargets.clear();
        super.cleanup();
    }

    private void applyFracturedCritBonus(WarlordsPlayer player, WarlordsDamageHealingEvent event, FloatModifiable modifiable, float bonusPerStack) {
        if (!isValidFracturedEvent(player, event)) {
            return;
        }

        FracturedData fracturedData = fracturedTargets.get(event.getWarlordsEntity().getUuid());
        if (fracturedData == null || fracturedData.stacks <= 0) {
            return;
        }

        modifiable.addModifier(
                FloatModifiable.ModifierType.ADDITIVE,
                getTitleName(),
                fracturedData.stacks * bonusPerStack
        );
    }

    private boolean isValidFracturedEvent(WarlordsPlayer player, WarlordsDamageHealingEvent event) {
        if (!event.isDamageInstance()) {
            return false;
        }
        if (event.getSource() != player) {
            return false;
        }
        if (event.getWarlordsEntity() == player) {
            return false;
        }
        if (event.getFlags().contains(InstanceFlags.RECURSIVE)) {
            return false;
        }
        return true;
    }

    private void tickFracturedTargets() {
        Iterator<Map.Entry<UUID, FracturedData>> iterator = fracturedTargets.entrySet().iterator();
        while (iterator.hasNext()) {
            FracturedData fracturedData = iterator.next().getValue();
            fracturedData.ticksLeft--;

            if (fracturedData.ticksLeft <= 0) {
                fracturedData.removeHologram();
                iterator.remove();
            }
        }
    }

    private float getCritChanceBonusPerStack() {
        return critChanceBonusPerStack + critChanceBonusPerStackPerLevel * getTitleLevel();
    }

    private float getCritMultiplierBonusPerStack() {
        return critMultiplierBonusPerStack + critMultiplierBonusPerStackPerLevel * getTitleLevel();
    }

    private class FracturedData {

        private final WarlordsEntity target;
        private final WarlordsNPC targetMob;
        private MobHologram.CustomHologramLine hologramLine;
        private int stacks;
        private int ticksLeft;

        private FracturedData(WarlordsEntity target) {
            this.target = target;
            this.targetMob = target instanceof WarlordsNPC warlordsNPC ? warlordsNPC : null;
        }

        private void addStack() {
            stacks = Math.min(maxStacks, stacks + 1);
            ticksLeft = stackDurationSeconds * 20;
        }

        private void updateHologram() {
            if (targetMob == null) {
                return;
            }

            if (hologramLine == null) {
                hologramLine = new MobHologram.CustomHologramLine(this::getHologramText);
                targetMob.getMobHologram().getCustomHologramLines().add(hologramLine);
            }

            targetMob.getMobHologram().update();
        }

        private Component getHologramText() {
            return Component.text("Fractured: ", NamedTextColor.RED)
                    .append(Component.text(stacks, NamedTextColor.GRAY))
                    .append(Component.text("/", NamedTextColor.DARK_GRAY))
                    .append(Component.text(maxStacks, NamedTextColor.GRAY));
        }

        private void removeHologram() {
            if (hologramLine == null) {
                return;
            }

            hologramLine.setDelete(true);

            if (targetMob != null) {
                targetMob.getMobHologram().update();
            }

            hologramLine = null;
        }
    }
}