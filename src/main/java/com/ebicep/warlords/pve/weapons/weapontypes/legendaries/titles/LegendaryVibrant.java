package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.PassiveCounter;
import com.ebicep.warlords.util.bukkit.LocationUtils;
import com.ebicep.warlords.util.java.NumberFormat;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.springframework.data.annotation.Transient;

import java.util.*;
import java.util.stream.Collectors;

public class LegendaryVibrant extends AbstractLegendaryWeapon implements GardenOfHesperidesTitle, PassiveCounter {

    @Transient
    private int initialDelaySeconds;
    @Transient
    private int orbDurationSeconds;
    @Transient
    private float orbReturnPercent;

    private static final class VibrantTabulation {
        double damageTaken;
    }

    @Transient
    private int orbIntervalSeconds;
    @Transient
    private int orbCount;
    public static final ItemStack ORB_ITEM = new ItemStack(Material.SUNFLOWER);
    public static final float ORB_OFFSET = 1.75f;

    @Transient
    private int damageTakenPercent;
    @Transient
    private int damageTakenPercentPerLevel;
    @Transient
    private int damageCap;
    @Transient
    private int energyCap;
    @Transient
    private int energyCapPerLevel;

    @Transient
    private int secondCounter = 0;

    public LegendaryVibrant() {
    }

    public LegendaryVibrant(UUID uuid) {
        super(uuid);
    }

    public LegendaryVibrant(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);
        this.secondCounter = initialDelaySeconds;

        final VibrantTabulation tabulation = new VibrantTabulation();

        player.getCooldownManager().addCooldown(new PermanentCooldown<>(
                getTitleName(),
                null,
                LegendaryFulcrum.class,
                null,
                player,
                CooldownTypes.WEAPON,
                cooldownManager -> {
                },
                false,
                (cooldown, ticksElapsed) -> {
                    if (ticksElapsed % 20 != 0 || secondCounter <= 0) {
                        return;
                    }
                    secondCounter--;
                    if (secondCounter == 0) {
                        secondCounter = orbIntervalSeconds;
                        float accumulatedDamage = (float) tabulation.damageTaken;
                        tabulation.damageTaken = 0;
                        generateOrbs(player, accumulatedDamage);
                    }
                }
        ).addModifier(Modifier.ON_INCOMING_DAMAGE, (event, currentDamageValue, isCrit) -> {
                    tabulation.damageTaken += currentDamageValue;
                }
        ));
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        orbIntervalSeconds = getValue("orbIntervalSeconds", int.class);
        orbCount = getValue("orbCount", int.class);
        damageTakenPercent = getValue("damageTakenPercent", int.class);
        damageTakenPercentPerLevel = getValue("damageTakenPercentPerLevel", int.class);
        damageCap = getValue("damageCap", int.class);
        energyCap = getValue("energyCap", int.class);
        energyCapPerLevel = getValue("energyCapPerLevel", int.class);
        initialDelaySeconds = getValue("initialDelaySeconds", int.class);
        orbDurationSeconds = getValue("orbDurationSeconds", int.class);
        orbReturnPercent = getValue("orbReturnPercent", float.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                (float) orbIntervalSeconds,
                orbCount,
                damageTakenPercent + damageTakenPercentPerLevel * titleLevel,
                (float) initialDelaySeconds,
                NumberFormat.addCommas(damageCap),
                energyCap + energyCapPerLevel * titleLevel,
                (float) orbDurationSeconds,
                orbReturnPercent
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.VIBRANT;
    }

    private void generateOrbs(WarlordsEntity player, float damageTaken) {
        damageTaken = Math.min(damageCap, damageTaken);
        if (damageTaken == 0) {
            return;
        }
        float damageTakenMultiplier = (damageTakenPercent + damageTakenPercentPerLevel * getTitleLevel()) / 100f;
        float energyPerOrb = Math.min(energyCap + energyCapPerLevel * getTitleLevel(), damageTaken * damageTakenMultiplier) / orbCount;
        List<ItemDisplay> itemDisplays = LocationUtils
                .getCircle(LocationUtils.getGroundLocation(player.getLocation()), 3, orbCount)
                .stream()
                .map(location -> player.getWorld().spawn(
                        location.clone().add(0, ORB_OFFSET, 0),
                        ItemDisplay.class,
                        false,
                        itemDisplay -> itemDisplay.setItemStack(ORB_ITEM)
                ))
                .collect(Collectors.toList());
        new GameRunnable(player.getGame()) {
            int ticksElapsed = 0;

            @Override
            public void run() {
                for (int i = 0; i < itemDisplays.size(); i++) {
                    ItemDisplay itemDisplay = itemDisplays.get(i);
                    itemDisplay.setRotation(itemDisplay.getLocation().getYaw() + 10, 0);
                    Location orbLocation = itemDisplay.getLocation();
                    Optional<WarlordsEntity> optionalWarlordsEntity = PlayerFilter
                            .entitiesAround(orbLocation.clone().subtract(0, ORB_OFFSET, 0), 1.35, 1.35, 1.35)
                            .aliveTeammatesOf(player)
                            .findFirst();
                    if (optionalWarlordsEntity.isEmpty()) {
                        continue;
                    }
                    WarlordsEntity warlordsEntity = optionalWarlordsEntity.get();
                    warlordsEntity.playSound(warlordsEntity.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1, 2);
                    warlordsEntity.addEnergy(player, "Energy Orb", energyPerOrb);
                    itemDisplay.remove();
                    itemDisplays.remove(i);
                    i--;
                }
                if (ticksElapsed++ >= orbDurationSeconds * 20 || itemDisplays.isEmpty()) {
                    for (ItemDisplay itemDisplay : itemDisplays) {
                        EffectUtils.playParticleLinkAnimation(itemDisplay.getLocation(), player.getLocation(), 255, 255, 0, 1);
                        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1, 2);
                        player.addEnergy(player, "Energy Orb", energyPerOrb * orbReturnPercent / 100f);
                        itemDisplay.remove();
                    }
                    this.cancel();
                }
            }
        }.runTaskTimer(0, 0);
    }

    @Override
    public int getCounter() {
        return secondCounter;
    }
}
