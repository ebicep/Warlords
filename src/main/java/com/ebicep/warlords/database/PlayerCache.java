package com.ebicep.warlords.database;

import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.cache.StatPushUp;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.database.repositories.player.pojos.pve.DatabasePlayerPvE;

import javax.annotation.Nullable;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.LongSupplier;

/**
 * The loaded players of each collection.
 * <p>
 * Players are saved whole, so two objects for one player would overwrite each other's changes. An evicted player is
 * remembered for as long as anything still holds it, and comes back as the same object when loaded or saved again.
 */
public final class PlayerCache {

    private final ConcurrentHashMap<PlayersCollections, ConcurrentHashMap<UUID, DatabasePlayer>> players = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<PlayersCollections, ConcurrentHashMap<UUID, WeakReference<DatabasePlayer>>> evicted = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Usage> usages = new ConcurrentHashMap<>();
    private final AtomicInteger runningLoads = new AtomicInteger();
    private final PlayerSaveTracker saves;
    private final LongSupplier nanoTime;

    PlayerCache(PlayerSaveTracker saves, LongSupplier nanoTime) {
        this.saves = saves;
        this.nanoTime = nanoTime;
        for (PlayersCollections collection : PlayersCollections.VALUES) {
            players.put(collection, new ConcurrentHashMap<>());
            evicted.put(collection, new ConcurrentHashMap<>());
        }
    }

    ConcurrentHashMap<PlayersCollections, ConcurrentHashMap<UUID, DatabasePlayer>> players() {
        return players;
    }

    @Nullable
    public DatabasePlayer get(UUID uuid, PlayersCollections collection) {
        DatabasePlayer player = players.get(collection).get(uuid);
        if (player == null && evicted.get(collection).containsKey(uuid)) {
            player = players.get(collection).computeIfAbsent(uuid, k -> takeEvicted(uuid, collection));
        }
        if (player != null) {
            touch(uuid);
        }
        return player;
    }

    /**
     * Inserts or upgrades a cache entry. Never replaces a persisted player (id != null)
     * with a stub (id == null). Prefer an existing real entry over a newly loaded one.
     *
     * @return the instance that remains in the cache (may differ from {@code candidate})
     */
    DatabasePlayer cache(PlayersCollections collection, DatabasePlayer candidate) {
        UUID uuid = candidate.getUuid();
        touch(uuid);
        return players.get(collection).compute(uuid, (k, cached) -> {
            DatabasePlayer existing = cached != null ? cached : takeEvicted(uuid, collection);
            DatabasePlayer selected;
            if (existing == null || existing.getId() == null && candidate.getId() != null) {
                selected = candidate;
            } else {
                selected = existing;
            }
            StatPushUp.warmAll(selected);
            // so that whoever only holds the pve stats still holds the player
            DatabasePlayerPvE pveStats = selected.getPveStats();
            if (pveStats != null) {
                pveStats.setDatabasePlayer(selected);
            }
            return selected;
        });
    }

    void queueSave(DatabasePlayer player, PlayersCollections collection) {
        UUID uuid = player.getUuid();
        if (uuid == null) {
            return;
        }
        // queued before looking at the cache, as evict does the opposite
        saves.queue(player, collection);
        DatabasePlayer cached = players.get(collection).computeIfAbsent(uuid, k -> {
            WeakReference<DatabasePlayer> reference = evicted.get(collection).get(uuid);
            return reference != null && reference.get() == player ? takeEvicted(uuid, collection) : null;
        });
        if (cached != null) {
            touch(uuid);
        }
    }

    /**
     * No one is evicted until the returned load is closed. Begin it before reading from the database and close it after
     * caching what was read, otherwise what was read could be older than what an evicted player was saved with.
     */
    public Load beginLoad() {
        runningLoads.incrementAndGet();
        return new Load();
    }

    /**
     * Removes the player from every collection, except those with a save queued or running.
     *
     * @return false if any are left
     */
    boolean evict(UUID uuid) {
        if (isBusy(uuid)) {
            return false;
        }
        boolean removedAll = true;
        for (PlayersCollections collection : PlayersCollections.VALUES) {
            removedAll &= players.get(collection).computeIfPresent(uuid, (k, player) -> {
                if (saves.isPending(uuid, collection) || runningLoads.get() > 0) {
                    return player;
                }
                evicted.get(collection).put(uuid, new WeakReference<>(player));
                return null;
            }) == null;
        }
        if (removedAll) {
            usages.remove(uuid);
        }
        return removedAll;
    }

    /**
     * Forgets the player completely, so that they are next loaded from the database even if something still holds them.
     *
     * @return false if a save or load is in the way
     */
    public boolean discard(UUID uuid) {
        if (!evict(uuid)) {
            return false;
        }
        evicted.values().forEach(references -> references.remove(uuid));
        return true;
    }

    public void clear(PlayersCollections collection) {
        evicted.get(collection).clear();
        players.get(collection).clear();
    }

    /**
     * Whether any save of the player is queued or running, or anyone is being loaded.
     */
    boolean isBusy(UUID uuid) {
        if (runningLoads.get() > 0) {
            return true;
        }
        for (PlayersCollections collection : PlayersCollections.VALUES) {
            if (saves.isPending(uuid, collection)) {
                return true;
            }
        }
        return false;
    }

    Set<UUID> cachedPlayers() {
        Set<UUID> uuids = new HashSet<>();
        players.values().forEach(cached -> uuids.addAll(cached.keySet()));
        return uuids;
    }

    void touch(UUID uuid) {
        usages.put(uuid, new Usage(nanoTime.getAsLong(), false));
    }

    /**
     * Players put straight into the maps count as used from when they are first asked about.
     */
    Usage usage(UUID uuid) {
        return usages.computeIfAbsent(uuid, k -> new Usage(nanoTime.getAsLong(), false));
    }

    long nanosSince(Usage usage) {
        return nanoTime.getAsLong() - usage.lastUsed;
    }

    /**
     * Saves the player once more before they are evicted, in case something changed without being queued. Players that
     * were never in the database are left out, so that looking someone up doesn't add them to it.
     *
     * @return false if the player has been used since
     */
    boolean queueFinalSave(UUID uuid, Usage usage) {
        if (!usages.replace(uuid, usage, new Usage(usage.lastUsed, true))) {
            return false;
        }
        players.forEach((collection, cached) -> {
            DatabasePlayer player = cached.get(uuid);
            if (player != null && player.getId() != null) {
                saves.queue(player, collection);
            }
        });
        return true;
    }

    /**
     * Drops what is kept for players that are gone.
     */
    void forgetUnreachable() {
        evicted.values().forEach(references -> references.values().removeIf(reference -> reference.get() == null));
        usages.keySet().removeIf(uuid -> players.values().stream().noneMatch(cached -> cached.containsKey(uuid)));
    }

    /**
     * @param inUse who is online or in a game
     */
    public List<String> describe(Set<UUID> inUse) {
        List<String> lines = new ArrayList<>();
        for (PlayersCollections collection : PlayersCollections.ACTIVE_COLLECTIONS) {
            Collection<DatabasePlayer> cached = players.get(collection).values();
            lines.add(collection.name + ": " + cached.size() + " cached"
                    + ", " + cached.stream().filter(player -> player.getId() == null).count() + " never saved"
                    + ", " + saves.queuedCount(collection) + " queued"
                    + ", " + saves.savingCount(collection) + " saving");
        }
        Set<UUID> offline = cachedPlayers();
        offline.removeAll(inUse);
        lines.add("Offline players: " + offline.size() + ", loads running: " + runningLoads.get());
        return lines;
    }

    /**
     * Only call while computing the player's cache entry.
     */
    @Nullable
    private DatabasePlayer takeEvicted(UUID uuid, PlayersCollections collection) {
        WeakReference<DatabasePlayer> reference = evicted.get(collection).remove(uuid);
        return reference == null ? null : reference.get();
    }

    record Usage(long lastUsed, boolean finalSaveQueued) {
    }

    public final class Load implements AutoCloseable {

        private final AtomicBoolean closed = new AtomicBoolean();

        private Load() {
        }

        @Override
        public void close() {
            if (closed.compareAndSet(false, true)) {
                runningLoads.decrementAndGet();
            }
        }
    }

}
