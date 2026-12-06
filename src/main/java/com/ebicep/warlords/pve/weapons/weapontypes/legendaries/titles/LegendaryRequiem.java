package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.events.player.ingame.WarlordsDeathEvent;
import com.ebicep.warlords.game.Game;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.pve.DifficultyIndex;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.newitems.setbonus.sets.Summoner;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.PassiveCounter;
import com.ebicep.warlords.util.bukkit.HeadUtils;
import com.ebicep.warlords.util.java.RandomCollection;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.Utils;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.inventory.ItemStack;
import org.springframework.data.annotation.Transient;

import java.util.*;

public class LegendaryRequiem extends AbstractLegendaryWeapon implements PassiveCounter {

    @Transient
    private int summonDurationSeconds;
    @Transient
    private int shiftTicks;

    @Transient
    private RandomCollection<Integer> spawnAmounts;
    public static final HashMap<DifficultyIndex, Mob> DIFFICULTY_SPAWNS = new HashMap<>() {{
        put(DifficultyIndex.EASY, Mob.REQUIEM_GUARDIAN);
        put(DifficultyIndex.NORMAL, Mob.REQUIEM_GUARDIAN);
        put(DifficultyIndex.HARD, Mob.REQUIEM_GUARDIAN);
        put(DifficultyIndex.EXTREME, Mob.REQUIEM_GUARDIAN);
        put(DifficultyIndex.ENDLESS, Mob.REQUIEM_GUARDIAN);
    }};
    public static final ItemStack CHESTPLATE = com.ebicep.warlords.util.warlords.Utils.applyColorTo(Material.LEATHER_CHESTPLATE, 255, 200, 0);
    public static final ItemStack LEGGINGS = com.ebicep.warlords.util.warlords.Utils.applyColorTo(Material.LEATHER_LEGGINGS, 255, 200, 0);
    public static final ItemStack BOOTS = com.ebicep.warlords.util.warlords.Utils.applyColorTo(Material.LEATHER_BOOTS, 255, 200, 0);
    @Transient
    private int spawnLimit;
    @Transient
    private int cooldownSeconds;
    @Transient
    private int cooldownSecondsPerLevel;

    @Transient
    private int counter = 0;

    public LegendaryRequiem() {
    }

    public LegendaryRequiem(UUID uuid) {
        super(uuid);
    }

    public LegendaryRequiem(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);
        this.counter = 0;

        DifficultyIndex difficulty = pveOption.getDifficulty();

        Game game = player.getGame();
        int cooldown = (cooldownSeconds + cooldownSecondsPerLevel * getTitleLevel()) * 20;

        new GameRunnable(game) {

            final HashSet<AbstractMob> allSpawnedMobs = new HashSet<>();
            int ticksElapsed = -1;
            int shiftTickTime = 0;

            @Override
            public void run() {
                ticksElapsed++;
                counter = (ticksElapsed % cooldown) / 20;
                if (player.isDead()) {
                    return;
                }
                if (player.isSneaking()) {
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1, .5f + .05f * shiftTickTime);
                    shiftTickTime++;
                    if (shiftTickTime == shiftTicks) {
                        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1, 2);
                        allSpawnedMobs.forEach(mob -> {
                            if (pveOption.getMobs().contains(mob)) {
                                mob.getWarlordsNPC().die(mob.getWarlordsNPC(), WarlordsDeathEvent.DeathInfoBuilder.create().setForced(true));
                                pveOption.despawnMob(mob);
                            }
                        });
                        allSpawnedMobs.clear();
                        shiftTickTime = -20;
                    }
                } else {
                    shiftTickTime = 0;
                }
                if (ticksElapsed % cooldown != 0) {
                    return;
                }
                int spawnAmount = spawnAmounts.next();
                int alliedNPCs = (int) game.warlordsNPCs()
                                           .filter(warlordsNPC -> warlordsNPC.isTeammate(player))
                                           .count();
                if (alliedNPCs + spawnAmount > spawnLimit) {
                    spawnAmount = spawnLimit - alliedNPCs;
                }
                if (spawnAmount <= 0) {
                    return;
                }
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1, 2);
                HashSet<AbstractMob> spawnedMobs = new HashSet<>();
                for (int i = 0; i < spawnAmount; i++) {
                    AbstractMob mob = DIFFICULTY_SPAWNS.getOrDefault(difficulty, Mob.REQUIEM_GUARDIAN).createMob(player.getLocation());
                    updateMobEquipment(mob, player);
                    allSpawnedMobs.add(mob);
                    spawnedMobs.add(mob);
                    if (player.getTeam() == null) {
                        return;
                    }
                    Summoner.applyToSummon(mob, player);
                    pveOption.spawnNewMob(mob, player.getTeam());
                    Summoner.applyToSummon(mob, player);
                }
                new GameRunnable(game) {
                    @Override
                    public void run() {
                        spawnedMobs.forEach(mob -> {
                            if (pveOption.getMobs().contains(mob)) {
                                mob.getWarlordsNPC().die(mob.getWarlordsNPC(), WarlordsDeathEvent.DeathInfoBuilder.create().setForced(true));
                                pveOption.despawnMob(mob);
                            }
                        });
                        spawnedMobs.clear();
                    }
                }.runTaskLater(20 * summonDurationSeconds);
            }
        }.runTaskTimer(100, 0);
    }

    private static void updateMobEquipment(AbstractMob mob, WarlordsPlayer player) {
        mob.setEquipment(new Utils.SimpleEntityEquipment(
                HeadUtils.getHead(player.getUuid()),
                CHESTPLATE,
                LEGGINGS,
                BOOTS,
                mob.getEquipment().getItemInMainHand(),
                mob.getEquipment().getItemInOffHand()
        ));
        mob.updateEquipment();
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        spawnLimit = getValue("spawnLimit", int.class);
        cooldownSeconds = getValue("cooldownSeconds", int.class);
        cooldownSecondsPerLevel = getValue("cooldownSecondsPerLevel", int.class);
        summonDurationSeconds = getValue("summonDurationSeconds", int.class);
        shiftTicks = getValue("shiftTicks", int.class);
        spawnAmounts = new RandomCollection<>();
        getMapValue("spawnAmountWeights", double.class).forEach((amount, weight) -> spawnAmounts.add(weight, Integer.parseInt(amount)));
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                cooldownSeconds + cooldownSecondsPerLevel * titleLevel,
                (float) summonDurationSeconds,
                shiftTicks
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.REQUIEM;
    }

    @Override
    public int getCounter() {
        return (cooldownSeconds + cooldownSecondsPerLevel * getTitleLevel()) - counter;
    }
}
