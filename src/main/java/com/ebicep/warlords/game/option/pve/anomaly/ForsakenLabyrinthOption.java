package com.ebicep.warlords.game.option.pve.anomaly;

import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.events.game.WarlordsGameTriggerWinEvent;
import com.ebicep.warlords.events.player.ingame.WarlordsDeathEvent;
import com.ebicep.warlords.game.Game;
import com.ebicep.warlords.game.Team;
import com.ebicep.warlords.game.option.marker.scoreboard.ScoreboardHandler;
import com.ebicep.warlords.game.option.marker.scoreboard.SimpleScoreboardHandler;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsNPC;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.player.ingame.instances.InstanceFlags;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.util.bukkit.ItemBuilder;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.Utils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.CompassMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Forsaken Labyrinth: defeat the guardians of randomly placed cryptic keys, carry every key to the
 * central altar, then defeat Ghoulcaller and any remaining enemies. Players who stray too far from
 * each other are punished.
 */
public class ForsakenLabyrinthOption extends AbstractAnomalyOption {

    private static final int COLLECTION_DURATION_TICKS = 6 * 60 * GameRunnable.SECOND;
    private static final int BOSS_SPAWN_DELAY_TICKS = 3 * GameRunnable.SECOND;
    private static final int BASE_GUARDS_PER_KEY = 3;
    private static final int GUARDS_PER_PLAYER = 2;
    private static final int MAX_SCATTER_ATTEMPTS = 80;
    private static final int GROUND_SEARCH_RANGE = 8;
    private static final double GUARD_SPAWN_MIN_DISTANCE = 4;
    private static final double GUARD_SPAWN_MAX_DISTANCE = 8;
    private static final double GUARDIAN_PROXIMITY_RADIUS_SQUARED = 12 * 12;
    private static final double ALTAR_RADIUS_SQUARED = 5 * 5;
    private static final double COMPASS_RANGE_SQUARED = 40 * 40;
    private static final int COMPASS_UPDATE_TICKS = 10;
    // hotbar 0-4 are abilities, 5 is Undying Army's bone, 7 is the Upgrade Talisman and 8 is the legendary weapon ability
    private static final int COMPASS_SLOT = 6;
    private static final int KEY_SLOT = 40; // off hand
    private static final int SEPARATION_INTERVAL_TICKS = 4 * GameRunnable.SECOND;
    private static final double SEPARATION_SAFE_DISTANCE = 20;
    private static final float SEPARATION_DAMAGE_PER_BLOCK = 0.005f;
    private static final float SEPARATION_MAX_DAMAGE = 0.2f;
    private static final Particle.DustOptions ALTAR_DUST = new Particle.DustOptions(Color.fromRGB(120, 200, 140), 1.4f);
    private static final ItemStack KEY_ITEM = new ItemBuilder(Material.TRIAL_KEY)
            .name(Component.text("Cryptic Key", NamedTextColor.GOLD))
            .lore(
                    Component.text("An ancient key sealed within the labyrinth.", NamedTextColor.GRAY),
                    Component.text("Offer it at the altar in the center.", NamedTextColor.AQUA),
                    Component.text("Dying returns this key to its guardians.", NamedTextColor.RED)
            )
            .glow()
            .get();
    private static final ItemStack COMPASS_ITEM = new ItemBuilder(Material.COMPASS)
            .name(Component.text("Key Finder", NamedTextColor.GREEN))
            .lore(
                    Component.text("Points to a nearby key within 40 blocks.", NamedTextColor.GRAY),
                    Component.text("While carrying a key, points to the altar.", NamedTextColor.GRAY)
            )
            .unbreakable()
            .get();

    private final boolean[] cacheEligibility = new boolean[3];
    private final List<CrypticKey> keys = new ArrayList<>();
    private final Map<UUID, CarrierState> carriers = new HashMap<>();
    private final Map<UUID, Location> detectedKeys = new HashMap<>();

    private Location altarLocation;
    private List<Location> keyLocations;
    private AbstractMob activeBoss;
    private SimpleScoreboardHandler objectiveScoreboardHandler;
    private int preparationTicks = START_DELAY_TICKS;
    private int collectionTicksRemaining;
    private int bossSpawnDelayTicks;
    private int keysRequired;
    private int keysOffered;
    private boolean collectionStarted;
    private boolean bossPhase;
    private boolean failed;

    @Override
    public void register(@Nonnull Game game) {
        super.register(game);
        altarLocation = game.getMarkers(LabyrinthAltarMarker.class)
                .stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Forsaken Labyrinth requires an altar marker"))
                .getLocation()
                .clone();
        keyLocations = game.getMarkers(LabyrinthKeyMarker.class)
                .stream()
                .map(marker -> marker.getLocation().clone())
                .toList();
        if (keyLocations.isEmpty()) {
            throw new IllegalStateException("Forsaken Labyrinth requires key markers");
        }

        game.registerEvents(new Listener() {
            @EventHandler(priority = EventPriority.HIGHEST)
            public void onKeyPickup(EntityPickupItemEvent event) {
                CrypticKey key = getKeyByDrop(event.getItem());
                if (key == null) {
                    return;
                }
                event.setCancelled(true);
                if (!(event.getEntity() instanceof Player player)) {
                    return;
                }
                WarlordsEntity warlordsEntity = Warlords.getPlayer(player);
                if (!(warlordsEntity instanceof WarlordsPlayer warlordsPlayer)
                        || warlordsPlayer.getGame() != game
                        || warlordsPlayer.isDead()
                        || completed
                        || failed
                        || bossPhase
                        || bossSpawnDelayTicks > 0) {
                    return;
                }
                if (!key.unlocked) {
                    if (!key.guardsSpawned) {
                        spawnGuards(key);
                    }
                    player.sendActionBar(Component.text("Defeat the key's guardians before picking it up.", NamedTextColor.RED));
                    return;
                }
                if (carriers.containsKey(warlordsPlayer.getUuid())) {
                    player.sendActionBar(Component.text("You are already carrying a cryptic key.", NamedTextColor.RED));
                    return;
                }
                assignCarrier(key, warlordsPlayer, player);
            }

            @EventHandler(ignoreCancelled = true)
            public void onInventoryPickup(InventoryPickupItemEvent event) {
                if (getKeyByDrop(event.getItem()) != null) {
                    event.setCancelled(true);
                }
            }

            @EventHandler(ignoreCancelled = true)
            public void onDrop(PlayerDropItemEvent event) {
                if (isKey(event.getItemDrop().getItemStack()) || isCompass(event.getItemDrop().getItemStack())) {
                    event.setCancelled(true);
                }
            }

            @EventHandler(ignoreCancelled = true)
            public void onSwap(PlayerSwapHandItemsEvent event) {
                if (isKey(event.getMainHandItem()) || isKey(event.getOffHandItem())) {
                    event.setCancelled(true);
                }
            }

            @EventHandler(ignoreCancelled = true)
            public void onInventoryClick(InventoryClickEvent event) {
                if (!(event.getWhoClicked() instanceof Player player) || !isCarrier(player)) {
                    return;
                }
                if (isKey(event.getCurrentItem()) || isKey(event.getCursor())) {
                    event.setCancelled(true);
                }
            }
        });

        game.registerGameMarker(ScoreboardHandler.class, objectiveScoreboardHandler = new SimpleScoreboardHandler(5, "forsaken_labyrinth") {
            @Nonnull
            @Override
            public List<Component> computeLines(@Nullable WarlordsPlayer player) {
                return getObjectiveScoreboard();
            }
        });
    }

    @Override
    protected boolean[] getCacheEligibility() {
        return cacheEligibility;
    }

    @Override
    protected boolean handleSpecialDeath(WarlordsDeathEvent event) {
        WarlordsEntity dead = event.getWarlordsEntity();
        if (dead instanceof WarlordsPlayer warlordsPlayer && carriers.containsKey(warlordsPlayer.getUuid())) {
            returnCarriedKey(warlordsPlayer, warlordsPlayer.getName() + " fell, and the cryptic key returned to its guardians.");
            return false;
        }
        if (!(dead instanceof WarlordsNPC warlordsNPC)) {
            return false;
        }
        AbstractMob mob = warlordsNPC.getMob();
        if (mob == null) {
            return false;
        }
        for (CrypticKey key : keys) {
            if (!key.guards.remove(mob)) {
                continue;
            }
            if (key.guardsSpawned && key.guards.isEmpty() && key.carrier == null) {
                unlockKey(key);
            }
            break;
        }
        return false;
    }

    @Override
    public void start(@Nonnull Game game) {
        new GameRunnable(game) {
            @Override
            public void run() {
                beginCollection();
            }
        }.runTaskLater(START_DELAY_TICKS);

        new GameRunnable(game) {
            @Override
            public void run() {
                if (completed || failed) {
                    cancel();
                    return;
                }
                incrementTicks();
                if (objectiveScoreboardHandler != null && getTicksElapsed() % 20 == 0) {
                    objectiveScoreboardHandler.markChanged();
                }
                if (preparationTicks > 0) {
                    preparationTicks--;
                    return;
                }
                if (getTicksElapsed() % SEPARATION_INTERVAL_TICKS == 0) {
                    applySeparationDamage();
                }
                if (getTicksElapsed() % COMPASS_UPDATE_TICKS == 0) {
                    updateCompasses();
                }
                if (bossSpawnDelayTicks > 0) {
                    bossSpawnDelayTicks--;
                    if (getTicksElapsed() % 5 == 0) {
                        showAltarParticles();
                    }
                    if (bossSpawnDelayTicks <= 0) {
                        startBossPhase();
                    }
                    return;
                }
                if (bossPhase) {
                    mobTick();
                    if (!allEnemiesDefeated()) {
                        return;
                    }
                    finishBoss();
                    return;
                }
                if (!collectionStarted) {
                    return;
                }

                handleAltarOfferings();
                if (completed || failed || bossPhase || bossSpawnDelayTicks > 0) {
                    return;
                }

                collectionTicksRemaining--;
                if (collectionTicksRemaining <= 0) {
                    failCollection("The labyrinth sealed its keys away.");
                    return;
                }
                if (collectionTicksRemaining % (60 * GameRunnable.SECOND) == 0) {
                    announce(Component.text(getCollectionSecondsRemaining() / 60 + " minute(s) remain to offer every key.", NamedTextColor.YELLOW));
                }

                mobTick();
                spawnGuardsNearPlayers();
                if (getTicksElapsed() % 5 == 0) {
                    showAltarParticles();
                    showKeyParticles();
                }
            }
        }.runTaskTimer(0, 1);
    }

    private void beginCollection() {
        if (completed || failed || collectionStarted) {
            return;
        }
        collectionStarted = true;
        collectionTicksRemaining = COLLECTION_DURATION_TICKS;
        keysRequired = Math.min(getScaledKeyCount(), keyLocations.size());

        List<Location> shuffled = new ArrayList<>(keyLocations);
        Collections.shuffle(shuffled);
        for (int i = 0; i < keysRequired; i++) {
            CrypticKey key = new CrypticKey(shuffled.get(i));
            key.drop = spawnKeyDrop(key.origin);
            keys.add(key);
        }

        announce(Component.text(keysRequired + (keysRequired == 1 ? " cryptic key is" : " cryptic keys are") + " hidden in the labyrinth.", NamedTextColor.GOLD));
        announce(Component.text("Defeat each key's guardians, then offer the keys at the altar in the center. You have 6 minutes.", NamedTextColor.AQUA));
        announce(Component.text("Your Key Finder points to keys within 40 blocks.", NamedTextColor.GREEN));
        if (playerCount() > 1) {
            announce(Component.text("Stay within 20 blocks of your allies, or the labyrinth will drain you.", NamedTextColor.RED));
        }
        game.forEachOnlinePlayer((player, team) -> player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 2, .8f));
        markObjectiveScoreboardChanged();
    }

    private int getScaledKeyCount() {
        int players = playerCount();
        if (players <= 1) {
            return 1;
        }
        if (players <= 4) {
            return 2;
        }
        return 3;
    }

    private Item spawnKeyDrop(Location location) {
        Item drop = location.getWorld().dropItem(location.clone().add(0, .35, 0), KEY_ITEM.clone());
        drop.setVelocity(new Vector());
        drop.setGravity(false);
        drop.setPickupDelay(Integer.MAX_VALUE);
        drop.setUnlimitedLifetime(true);
        drop.setGlowing(true);
        drop.setInvulnerable(true);
        return drop;
    }

    private void spawnGuardsNearPlayers() {
        for (CrypticKey key : keys) {
            if (key.guardsSpawned || key.unlocked || key.carrier != null) {
                continue;
            }
            boolean nearby = game.warlordsPlayers().anyMatch(player ->
                    !player.isDead()
                            && player.getLocation().getWorld() == key.origin.getWorld()
                            && player.getLocation().distanceSquared(key.origin) <= GUARDIAN_PROXIMITY_RADIUS_SQUARED
            );
            if (nearby) {
                spawnGuards(key);
            }
        }
    }

    private void spawnGuards(CrypticKey key) {
        if (key.guardsSpawned) {
            return;
        }
        key.guardsSpawned = true;
        int guardCount = BASE_GUARDS_PER_KEY + GUARDS_PER_PLAYER * playerCount();
        for (int i = 0; i < guardCount; i++) {
            Location spawnLocation = findOpenGroundAround(key.origin, GUARD_SPAWN_MIN_DISTANCE, GUARD_SPAWN_MAX_DISTANCE);
            if (spawnLocation == null) {
                spawnLocation = key.origin.clone();
            }
            AbstractMob mob = getRandomAnomalyMob().createMob(spawnLocation);
            key.guards.add(mob);
            spawnNewMob(mob, Team.RED);
        }
        if (key.guards.isEmpty()) {
            unlockKey(key);
            return;
        }
        announce(Component.text("The guardians of a cryptic key have awakened!", NamedTextColor.RED));
        game.forEachOnlinePlayer((player, team) -> player.playSound(player.getLocation(), Sound.ENTITY_ZOMBIE_VILLAGER_CONVERTED, 1.2f, .6f));
        markObjectiveScoreboardChanged();
    }

    private void unlockKey(CrypticKey key) {
        key.unlocked = true;
        if (key.drop == null || !key.drop.isValid()) {
            key.drop = spawnKeyDrop(key.origin);
        }
        key.drop.setPickupDelay(0);
        announce(Component.text("A cryptic key is unguarded. Recover it and offer it at the altar.", NamedTextColor.GREEN));
        game.forEachOnlinePlayer((player, team) -> player.playSound(player.getLocation(), Sound.BLOCK_VAULT_OPEN_SHUTTER, 2, 1.2f));
        markObjectiveScoreboardChanged();
    }

    private void assignCarrier(CrypticKey key, WarlordsPlayer warlordsPlayer, Player player) {
        if (completed || failed || bossPhase || bossSpawnDelayTicks > 0 || key.carrier != null || !key.unlocked) {
            return;
        }
        removeKeyDrop(key);
        key.carrier = warlordsPlayer;
        ItemStack previousSlot = player.getInventory().getItem(KEY_SLOT) == null ? null : player.getInventory().getItem(KEY_SLOT).clone();
        player.getInventory().setItem(KEY_SLOT, KEY_ITEM.clone());
        player.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, Integer.MAX_VALUE, 0, false, false, true));
        carriers.put(warlordsPlayer.getUuid(), new CarrierState(key, previousSlot));

        announce(Component.text(warlordsPlayer.getName() + " recovered a cryptic key! Offer it at the altar.", NamedTextColor.GOLD));
        game.forEachOnlinePlayer((onlinePlayer, team) -> onlinePlayer.playSound(onlinePlayer.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 2, 1.35f));
        markObjectiveScoreboardChanged();
    }

    private void handleAltarOfferings() {
        Iterator<Map.Entry<UUID, CarrierState>> iterator = carriers.entrySet().iterator();
        while (iterator.hasNext()) {
            CarrierState state = iterator.next().getValue();
            WarlordsPlayer carrier = state.key.carrier;
            if (carrier == null || carrier.isDead() || !isInsideAltar(carrier.getLocation())) {
                continue;
            }
            iterator.remove();
            offerKey(state);
            if (completed || failed || bossPhase || bossSpawnDelayTicks > 0) {
                return;
            }
        }
    }

    private void offerKey(CarrierState state) {
        CrypticKey key = state.key;
        keys.remove(key);
        clearCarrierVisuals(key.carrier, state);
        key.carrier = null;
        keysOffered++;
        updateKeyCaches();
        ForsakenLabyrinthCurrencyOption.grantKeyReward(game);

        EffectUtils.displayParticle(Particle.SOUL_FIRE_FLAME, altarLocation.clone().add(0, 1, 0), 40, .6, 1, .6, .05);
        announce(Component.text("A cryptic key has been offered! (" + keysOffered + "/" + keysRequired + ")", NamedTextColor.GREEN));
        game.forEachOnlinePlayer((player, team) -> player.playSound(player.getLocation(), Sound.BLOCK_VAULT_ACTIVATE, 2, 1));
        markObjectiveScoreboardChanged();

        if (keysOffered >= keysRequired) {
            beginBossSpawnDelay();
        }
    }

    private void updateKeyCaches() {
        if (keysOffered * 2 >= keysRequired) {
            cacheEligibility[0] = true;
        }
        if (keysOffered >= keysRequired) {
            cacheEligibility[1] = true;
        }
    }

    private void returnCarriedKey(WarlordsPlayer warlordsPlayer, String summary) {
        CarrierState state = carriers.remove(warlordsPlayer.getUuid());
        if (state == null || completed || failed || bossPhase || bossSpawnDelayTicks > 0) {
            return;
        }
        CrypticKey key = state.key;
        clearCarrierVisuals(warlordsPlayer, state);
        clearKeyGuards(key);
        removeKeyDrop(key);
        key.carrier = null;
        key.unlocked = false;
        key.guardsSpawned = false;
        key.drop = spawnKeyDrop(key.origin);

        announce(Component.text(summary, NamedTextColor.RED));
        announce(Component.text("New guardians will rise when you return for it.", NamedTextColor.AQUA));
        game.forEachOnlinePlayer((player, team) -> player.playSound(player.getLocation(), Sound.BLOCK_VAULT_CLOSE_SHUTTER, 2, .6f));
        markObjectiveScoreboardChanged();
    }

    private void beginBossSpawnDelay() {
        if (bossPhase || completed || failed || bossSpawnDelayTicks > 0) {
            return;
        }
        bossSpawnDelayTicks = BOSS_SPAWN_DELAY_TICKS;
        clearAllKeys();
        clearHostileMobs();
        announce(Component.text("Every key has been offered. Ghoulcaller awakens in 3 seconds!", NamedTextColor.GOLD));
        game.forEachOnlinePlayer((player, team) -> player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 2, .6f));
        markObjectiveScoreboardChanged();
    }

    private void startBossPhase() {
        if (bossPhase || completed || failed) {
            return;
        }
        bossPhase = true;
        bossSpawnDelayTicks = 0;
        clearAllKeys();
        clearHostileMobs();

        Location spawnLocation = altarLocation.clone().add(0, 1, 0);
        activeBoss = Mob.GHOULCALLER.createMob(spawnLocation);
        spawnNewMob(activeBoss, Team.RED);

        announce(Component.text("Defeat Ghoulcaller and every remaining enemy to escape the labyrinth!", NamedTextColor.GOLD));
        Utils.playGlobalSound(spawnLocation, Sound.ENTITY_WITHER_SPAWN, 2, .6f);
        markObjectiveScoreboardChanged();
    }

    private boolean allEnemiesDefeated() {
        if (activeBoss != null) {
            WarlordsNPC bossNpc = activeBoss.getWarlordsNPC();
            if (bossNpc != null && bossNpc.isAlive()) {
                return false;
            }
        }
        return getMobs().stream().noneMatch(mob -> mob.getWarlordsNPC() != null && mob.getWarlordsNPC().isAlive());
    }

    private void finishBoss() {
        cacheEligibility[1] = true;
        cacheEligibility[2] = true;
        ForsakenLabyrinthCurrencyOption.grantBossReward(game);
        activeBoss = null;
        finishAnomaly(cacheEligibility, "The Forsaken Labyrinth was conquered.");
    }

    private void failCollection(String summary) {
        if (completed || failed) {
            return;
        }
        failed = true;
        clearAllKeys();
        clearHostileMobs();
        announce(Component.text(summary + " The anomaly has failed.", NamedTextColor.RED));
        game.forEachOnlinePlayer((player, team) -> player.playSound(player.getLocation(), Sound.ENTITY_WITHER_DEATH, 2, .7f));
        Bukkit.getPluginManager().callEvent(new WarlordsGameTriggerWinEvent(game, this, Team.RED));
        markObjectiveScoreboardChanged();
    }

    // separation damage: the further a player is from their nearest ally beyond 20 blocks, the more true damage they take
    private void applySeparationDamage() {
        List<WarlordsPlayer> alivePlayers = game.warlordsPlayers()
                .filter(WarlordsPlayer::isAlive)
                .toList();
        if (alivePlayers.size() < 2) {
            return;
        }
        for (WarlordsPlayer player : alivePlayers) {
            Location location = player.getLocation();
            double nearest = Double.MAX_VALUE;
            for (WarlordsPlayer other : alivePlayers) {
                if (other == player || other.getLocation().getWorld() != location.getWorld()) {
                    continue;
                }
                nearest = Math.min(nearest, other.getLocation().distance(location));
            }
            if (nearest == Double.MAX_VALUE || nearest <= SEPARATION_SAFE_DISTANCE) {
                continue;
            }
            float percent = (float) Math.min(SEPARATION_MAX_DAMAGE, SEPARATION_DAMAGE_PER_BLOCK * (nearest - SEPARATION_SAFE_DISTANCE));
            player.addInstance(InstanceBuilder
                    .damage()
                    .cause("Labyrinth's Grasp")
                    .source(player)
                    .value(player.getMaxHealth() * percent)
                    .flags(InstanceFlags.TRUE_DAMAGE, InstanceFlags.IGNORE_CRIT_MODIFIERS)
            );
            if (player.getEntity() instanceof Player bukkitPlayer) {
                bukkitPlayer.sendActionBar(Component.text("The labyrinth drains you. Regroup with your allies!", NamedTextColor.DARK_RED));
                bukkitPlayer.playSound(bukkitPlayer.getLocation(), Sound.ENTITY_WARDEN_HEARTBEAT, 1, .8f);
            }
        }
    }

    private void updateCompasses() {
        game.warlordsPlayers().forEach(warlordsPlayer -> {
            if (!(warlordsPlayer.getEntity() instanceof Player player)) {
                return;
            }
            ItemStack item = player.getInventory().getItem(COMPASS_SLOT);
            if (item == null || !(item.getItemMeta() instanceof CompassMeta compassMeta)) {
                return;
            }
            Location target = getCompassTarget(warlordsPlayer);
            notifyKeyDetected(warlordsPlayer, player, target);
            if (target != null) {
                compassMeta.setLodestoneTracked(false);
                compassMeta.setLodestone(target);
            } else {
                // a tracked lodestone with no lodestone block makes the compass spin
                compassMeta.setLodestoneTracked(true);
                compassMeta.setLodestone(player.getLocation().getBlock().getLocation());
            }
            item.setItemMeta(compassMeta);
        });
    }

    /**
     * Tells the player in chat when their Key Finder starts pointing at a key, once per key until it loses track of it.
     */
    private void notifyKeyDetected(WarlordsPlayer warlordsPlayer, Player player, @Nullable Location target) {
        UUID uuid = warlordsPlayer.getUuid();
        if (target == null || target == altarLocation) {
            detectedKeys.remove(uuid);
            return;
        }
        if (target.equals(detectedKeys.get(uuid))) {
            return;
        }
        detectedKeys.put(uuid, target);
        int distance = (int) Math.round(target.distance(player.getLocation()));
        player.sendMessage(Component.text("Your Key Finder senses a cryptic key nearby! ", NamedTextColor.GREEN)
                .append(Component.text("(" + distance + " blocks away)", NamedTextColor.GRAY)));
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1, 1.4f);
    }

    @Nullable
    private Location getCompassTarget(WarlordsPlayer warlordsPlayer) {
        if (bossPhase || bossSpawnDelayTicks > 0) {
            return null;
        }
        if (carriers.containsKey(warlordsPlayer.getUuid())) {
            return altarLocation;
        }
        Location location = warlordsPlayer.getLocation();
        Location closest = null;
        double closestDistance = COMPASS_RANGE_SQUARED;
        for (CrypticKey key : keys) {
            if (key.carrier != null || key.origin.getWorld() != location.getWorld()) {
                continue;
            }
            double distance = key.origin.distanceSquared(location);
            if (distance <= closestDistance) {
                closestDistance = distance;
                closest = key.origin;
            }
        }
        return closest;
    }

    private List<Component> getObjectiveScoreboard() {
        if (failed) {
            return List.of(Component.text("Keys Lost", NamedTextColor.RED));
        }
        if (completed) {
            return List.of(Component.text("Labyrinth Conquered", NamedTextColor.GREEN));
        }
        if (!collectionStarted) {
            int seconds = Math.max(0, (preparationTicks + GameRunnable.SECOND - 1) / GameRunnable.SECOND);
            return List.of(Component.text("Anomaly starts in: ", NamedTextColor.WHITE)
                    .append(Component.text(seconds + "s", NamedTextColor.YELLOW)));
        }
        Component keysLine = Component.text("Keys: ", NamedTextColor.WHITE)
                .append(Component.text(keysOffered + "/" + keysRequired, NamedTextColor.GOLD));
        if (bossSpawnDelayTicks > 0) {
            int seconds = Math.max(0, (bossSpawnDelayTicks + GameRunnable.SECOND - 1) / GameRunnable.SECOND);
            return List.of(
                    keysLine,
                    Component.text("Ghoulcaller awakens in: ", NamedTextColor.WHITE)
                            .append(Component.text(seconds + "s", NamedTextColor.RED))
            );
        }
        if (bossPhase) {
            List<Component> lines = new ArrayList<>();
            lines.add(keysLine);
            WarlordsNPC bossNpc = activeBoss != null ? activeBoss.getWarlordsNPC() : null;
            if (bossNpc != null && bossNpc.isAlive()) {
                lines.add(Component.text("Boss: ", NamedTextColor.WHITE).append(Component.text(bossNpc.getName(), NamedTextColor.RED)));
                lines.add(Component.text("Health: ", NamedTextColor.WHITE)
                        .append(Component.text("❤ " + Math.round(bossNpc.getCurrentHealth()), NamedTextColor.RED))
                        .append(Component.text(" / " + Math.round(bossNpc.getMaxHealth()), NamedTextColor.WHITE)));
            } else {
                long remaining = getMobs().stream().filter(mob -> mob.getWarlordsNPC() != null && mob.getWarlordsNPC().isAlive()).count();
                lines.add(Component.text("Enemies left: ", NamedTextColor.WHITE).append(Component.text(remaining, NamedTextColor.RED)));
            }
            return lines;
        }
        int seconds = getCollectionSecondsRemaining();
        return List.of(
                Component.text("Time: ", NamedTextColor.WHITE)
                        .append(Component.text(String.format("%d:%02d", seconds / 60, seconds % 60), NamedTextColor.YELLOW)),
                keysLine,
                Component.text("Caches: ", NamedTextColor.WHITE)
                        .append(Component.text(countCaches() + "/3", NamedTextColor.GREEN))
        );
    }

    private int countCaches() {
        int caches = 0;
        for (boolean earned : cacheEligibility) {
            if (earned) {
                caches++;
            }
        }
        return caches;
    }

    private int getCollectionSecondsRemaining() {
        return Math.max(0, (collectionTicksRemaining + GameRunnable.SECOND - 1) / GameRunnable.SECOND);
    }

    private void showAltarParticles() {
        Location center = altarLocation.clone().add(0, 1, 0);
        EffectUtils.displayParticle(Particle.SOUL, center, 4, .8, .6, .8, .01);
        for (int i = 0; i < 12; i++) {
            double angle = Math.PI * 2 * i / 12.0 + getTicksElapsed() * .04;
            Location point = altarLocation.clone().add(Math.cos(angle) * 4.5, .2, Math.sin(angle) * 4.5);
            EffectUtils.displayParticle(Particle.DUST, point, 1, ALTAR_DUST);
        }
    }

    private void showKeyParticles() {
        for (CrypticKey key : keys) {
            Location location = key.carrier != null
                    ? key.carrier.getLocation().clone().add(0, 1.2, 0)
                    : key.origin.clone().add(0, .5, 0);
            if (key.unlocked || key.carrier != null) {
                EffectUtils.displayParticle(Particle.END_ROD, location, 4, .25, .35, .25, .01);
            } else {
                EffectUtils.displayParticle(Particle.SMOKE, location, 4, .2, .3, .2, .01);
            }
        }
    }

    @Nullable
    private Location findOpenGroundAround(Location center, double minRadius, double maxRadius) {
        for (int attempt = 0; attempt < MAX_SCATTER_ATTEMPTS; attempt++) {
            double angle = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
            double distance = ThreadLocalRandom.current().nextDouble(minRadius, maxRadius);
            Location candidate = findOpenGroundLocation(
                    center,
                    center.getX() + Math.cos(angle) * distance,
                    center.getZ() + Math.sin(angle) * distance
            );
            if (candidate != null) {
                return candidate;
            }
        }
        return null;
    }

    @Nullable
    private Location findOpenGroundLocation(Location reference, double x, double z) {
        World world = reference.getWorld();
        int blockX = (int) Math.floor(x);
        int blockZ = (int) Math.floor(z);
        int startY = reference.getBlockY();
        int minY = Math.max(world.getMinHeight() + 1, startY - GROUND_SEARCH_RANGE);
        int maxY = Math.min(world.getMaxHeight() - 2, startY + GROUND_SEARCH_RANGE);
        for (int delta = 0; delta <= GROUND_SEARCH_RANGE; delta++) {
            int up = startY + delta;
            if (up <= maxY && isOpenSpawnSpace(world, blockX, up, blockZ)) {
                return new Location(world, blockX + 0.5, up, blockZ + 0.5);
            }
            int down = startY - delta;
            if (delta != 0 && down >= minY && isOpenSpawnSpace(world, blockX, down, blockZ)) {
                return new Location(world, blockX + 0.5, down, blockZ + 0.5);
            }
        }
        return null;
    }

    private boolean isOpenSpawnSpace(World world, int x, int y, int z) {
        Block feet = world.getBlockAt(x, y, z);
        Block head = world.getBlockAt(x, y + 1, z);
        Block ground = world.getBlockAt(x, y - 1, z);
        return isSpawnableSpace(feet) && isSpawnableSpace(head) && ground.getType().isSolid();
    }

    private boolean isSpawnableSpace(Block block) {
        return block.isPassable() && !block.getType().isSolid() && !block.isLiquid();
    }

    private boolean isInsideAltar(Location location) {
        return location.getWorld() != null
                && location.getWorld().equals(altarLocation.getWorld())
                && location.distanceSquared(altarLocation) <= ALTAR_RADIUS_SQUARED;
    }

    @Nullable
    private CrypticKey getKeyByDrop(Item item) {
        for (CrypticKey key : keys) {
            if (key.drop != null && key.drop.getUniqueId().equals(item.getUniqueId())) {
                return key;
            }
        }
        return null;
    }

    private void clearAllKeys() {
        for (CrypticKey key : List.copyOf(keys)) {
            clearKeyGuards(key);
            removeKeyDrop(key);
        }
        keys.clear();
        for (CarrierState state : List.copyOf(carriers.values())) {
            clearCarrierVisuals(state.key.carrier, state);
        }
        carriers.clear();
    }

    private void clearKeyGuards(CrypticKey key) {
        for (AbstractMob guard : List.copyOf(key.guards)) {
            removeHostileMob(guard);
        }
        key.guards.clear();
    }

    private void removeKeyDrop(CrypticKey key) {
        if (key.drop == null) {
            return;
        }
        key.drop.remove();
        key.drop = null;
    }

    private void clearCarrierVisuals(@Nullable WarlordsPlayer carrier, CarrierState state) {
        if (carrier == null || !(carrier.getEntity() instanceof Player player)) {
            return;
        }
        player.removePotionEffect(PotionEffectType.GLOWING);
        player.getInventory().setItem(KEY_SLOT, state.previousSlot);
    }

    private void markObjectiveScoreboardChanged() {
        if (objectiveScoreboardHandler != null) {
            objectiveScoreboardHandler.markChanged();
        }
    }

    private boolean isCarrier(Player player) {
        return carriers.containsKey(player.getUniqueId());
    }

    private boolean isKey(@Nullable ItemStack itemStack) {
        return itemStack != null && itemStack.isSimilar(KEY_ITEM);
    }

    private boolean isCompass(@Nullable ItemStack itemStack) {
        return itemStack != null && itemStack.getType() == Material.COMPASS;
    }

    @Override
    public void updateInventory(@Nonnull WarlordsPlayer warlordsPlayer, Player player) {
        super.updateInventory(warlordsPlayer, player);
        player.getInventory().setItem(COMPASS_SLOT, COMPASS_ITEM.clone());
        if (carriers.containsKey(warlordsPlayer.getUuid())) {
            player.getInventory().setItem(KEY_SLOT, KEY_ITEM.clone());
        }
    }

    @Override
    public void onPlayerQuit(Player player) {
        WarlordsEntity warlordsEntity = Warlords.getPlayer(player);
        if (warlordsEntity instanceof WarlordsPlayer warlordsPlayer && carriers.containsKey(warlordsPlayer.getUuid()) && !completed && !failed) {
            returnCarriedKey(warlordsPlayer, warlordsPlayer.getName() + " left, and the cryptic key returned to its guardians.");
        }
    }

    @Override
    public void onGameCleanup(@Nonnull Game game) {
        clearAllKeys();
        activeBoss = null;
        super.onGameCleanup(game);
    }

    private static final class CrypticKey {
        private final Location origin;
        private final Set<AbstractMob> guards = ConcurrentHashMap.newKeySet();
        private Item drop;
        private boolean unlocked;
        private boolean guardsSpawned;
        private WarlordsPlayer carrier;

        private CrypticKey(Location origin) {
            this.origin = origin;
        }
    }

    private static final class CarrierState {
        private final CrypticKey key;
        private final ItemStack previousSlot;

        private CarrierState(CrypticKey key, @Nullable ItemStack previousSlot) {
            this.key = key;
            this.previousSlot = previousSlot;
        }
    }
}
