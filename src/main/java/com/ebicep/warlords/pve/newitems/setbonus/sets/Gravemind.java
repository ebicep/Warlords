package com.ebicep.warlords.pve.newitems.setbonus.sets;

import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.events.player.ingame.WarlordsDeathEvent;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.newitems.setbonus.BaseSet;
import com.ebicep.warlords.pve.newitems.setbonus.SetBonus;
import com.ebicep.warlords.util.bukkit.HeadUtils;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.Utils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.ArmorStand;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class Gravemind extends BaseSet {

    public static final ItemStack CHESTPLATE = Utils.applyColorTo(Material.LEATHER_CHESTPLATE, 255, 200, 0);
    public static final ItemStack LEGGINGS = Utils.applyColorTo(Material.LEATHER_LEGGINGS, 255, 200, 0);
    public static final ItemStack BOOTS = Utils.applyColorTo(Material.LEATHER_BOOTS, 255, 200, 0);

    private int killsRequired;
    private int mobsPerRelease;
    private int releaseIntervalSeconds;
    private int graveDurationSeconds;
    private int mobDurationSeconds;
    private int cooldownSeconds;

    @Override
    public void init() {
        super.init();
        this.killsRequired = getValue("killsRequired", int.class);
        this.mobsPerRelease = getValue("mobsPerRelease", int.class);
        this.releaseIntervalSeconds = getValue("releaseIntervalSeconds", int.class);
        this.graveDurationSeconds = getValue("graveDurationSeconds", int.class);
        this.mobDurationSeconds = getValue("mobDurationSeconds", int.class);
        this.cooldownSeconds = getValue("cooldownSeconds", int.class);
    }

    @Override
    public String getConfigFieldName() {
        return "gravemind";
    }

    @Override
    public Bonus create() {
        return new Bonus();
    }

    @Override
    public List<Object> getVariables() {
        return List.of(
                killsRequired,
                mobsPerRelease,
                (float) releaseIntervalSeconds,
                (float) mobDurationSeconds,
                (float) graveDurationSeconds,
                (float) cooldownSeconds
        );
    }

    public class Bonus implements SetBonus.Bonus {

        @Override
        public void apply(WarlordsPlayer warlordsPlayer) {
            warlordsPlayer.getGame().registerEvents(new Listener() {

                int kills = 0;
                boolean unavailable = false;

                @EventHandler
                public void onDeath(WarlordsDeathEvent event) {
                    if (unavailable || event.getWarlordsEntity().getTeam().equals(warlordsPlayer.getTeam())) {
                        return;
                    }
                    if (!Objects.equals(event.getKiller(), warlordsPlayer)) {
                        return;
                    }
                    kills++;
                    if (kills < killsRequired) {
                        return;
                    }
                    kills = 0;
                    unavailable = true;
                    spawnGrave(warlordsPlayer, event.getWarlordsEntity().getLocation(), () -> new GameRunnable(warlordsPlayer.getGame()) {
                        @Override
                        public void run() {
                            unavailable = false;
                        }
                    }.runTaskLater(cooldownSeconds * 20L));
                }

            });
        }

    }

    private void spawnGrave(WarlordsPlayer warlordsPlayer, Location location, Runnable onExpire) {
        Optional<PveOption> optionalPveOption = warlordsPlayer.getGame().getOption(PveOption.class).stream().findFirst();
        if (optionalPveOption.isEmpty() || warlordsPlayer.getTeam() == null) {
            onExpire.run();
            return;
        }
        PveOption pveOption = optionalPveOption.get();
        warlordsPlayer.playSound(warlordsPlayer.getLocation(), Sound.ENTITY_ZOMBIE_VILLAGER_CURE, .5f, .5f);
        warlordsPlayer.sendMessage(Component.text(
                "Your Gravemind summoned a Grave for " + graveDurationSeconds + " seconds!",
                NamedTextColor.GREEN
        ));
        ArmorStand grave = Utils.spawnArmorStand(location.clone().add(0, -1.4, 0), armorStand -> {
            armorStand.getEquipment().setHelmet(new ItemStack(Material.SKELETON_SKULL));
            armorStand.setMarker(true);
        });
        int releaseIntervalTicks = releaseIntervalSeconds * 20;
        int graveDurationTicks = graveDurationSeconds * 20;
        releaseMobs(warlordsPlayer, pveOption, location);
        warlordsPlayer.getCooldownManager().addCooldown(new RegularCooldown<>(
                "Gravemind Grave",
                "GRAVE",
                Gravemind.class,
                null,
                warlordsPlayer,
                CooldownTypes.ITEM,
                cooldownManager -> onExpire.run(),
                cooldownManager -> grave.remove(),
                false,
                graveDurationTicks,
                Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                    if (ticksElapsed % 20 == 0) {
                        EffectUtils.displayParticle(Particle.SOUL, location.clone().add(0, .5, 0), 8, .4, .3, .4, .02);
                    }
                    if (ticksElapsed > 0 && ticksElapsed % releaseIntervalTicks == 0 && ticksElapsed < graveDurationTicks) {
                        releaseMobs(warlordsPlayer, pveOption, location);
                    }
                })
        ));
    }

    private void releaseMobs(WarlordsPlayer warlordsPlayer, PveOption pveOption, Location location) {
        Utils.playGlobalSound(location, Sound.BLOCK_SCULK_SHRIEKER_SHRIEK, 1, 1.5f);
        for (int i = 0; i < mobsPerRelease; i++) {
            spawnMob(warlordsPlayer, pveOption, location);
        }
    }

    private void spawnMob(WarlordsPlayer warlordsPlayer, PveOption pveOption, Location location) {
        AbstractMob mob = Mob.REQUIEM_GUARDIAN.createMob(location);
        mob.setEquipment(new Utils.SimpleEntityEquipment(
                HeadUtils.getHead(warlordsPlayer.getUuid()),
                CHESTPLATE,
                LEGGINGS,
                BOOTS,
                mob.getEquipment().getItemInMainHand(),
                mob.getEquipment().getItemInOffHand()
        ));
        mob.updateEquipment();
        Summoner.applyToSummon(mob, warlordsPlayer);
        pveOption.spawnNewMob(mob, warlordsPlayer.getTeam());
        Summoner.applyToSummon(mob, warlordsPlayer);
        new GameRunnable(warlordsPlayer.getGame()) {

            @Override
            public void run() {
                if (pveOption.getMobs().contains(mob)) {
                    mob.getWarlordsNPC().die(
                            mob.getWarlordsNPC(),
                            WarlordsDeathEvent.DeathInfoBuilder.create().setForced(true)
                    );
                    pveOption.despawnMob(mob);
                }
            }

        }.runTaskLater(Summoner.getSummonDurationTicks(warlordsPlayer, mobDurationSeconds * 20));
    }

}
