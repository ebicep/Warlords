package com.ebicep.warlords.database;

import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Removes players from the cache once they haven't been used for a while and everything about them is saved.
 */
public final class PlayerCacheEvictor {

    static final Duration KEEP_AFTER_USE = Duration.ofMinutes(15);
    /**
     * How many players can be saved or evicted each sweep, so that a payout to everyone doesn't end in a burst of saves.
     */
    static final int PLAYERS_PER_SWEEP = 50;

    private final PlayerCache cache;
    private final BooleanSupplier active;
    private final Supplier<Set<UUID>> inUse;
    private final Consumer<DatabasePlayer> onLifetimeEvicted;
    private int evictions;

    PlayerCacheEvictor(PlayerCache cache, BooleanSupplier active, Supplier<Set<UUID>> inUse, Consumer<DatabasePlayer> onLifetimeEvicted) {
        this.cache = cache;
        this.active = active;
        this.inUse = inUse;
        this.onLifetimeEvicted = onLifetimeEvicted;
    }

    /**
     * Call on the main thread, as code there gets a player, changes it, then queues its save.
     */
    void sweep() {
        if (!isActive()) {
            return;
        }
        Set<UUID> using = inUse.get();
        int remaining = PLAYERS_PER_SWEEP;
        for (UUID uuid : cache.cachedPlayers()) {
            if (using.contains(uuid)) {
                cache.touch(uuid);
                continue;
            }
            PlayerCache.Usage usage = cache.usage(uuid);
            if (remaining == 0 || cache.nanosSince(usage) < KEEP_AFTER_USE.toNanos()) {
                continue;
            }
            // evicted on a later sweep, once this has been saved
            boolean handled = usage.finalSaveQueued() ? evict(uuid) : cache.queueFinalSave(uuid, usage);
            if (handled) {
                remaining--;
            }
        }
        cache.forgetUnreachable();
    }

    public boolean isActive() {
        return active.getAsBoolean();
    }

    public int evictions() {
        return evictions;
    }

    private boolean evict(UUID uuid) {
        DatabasePlayer lifetime = cache.players().get(PlayersCollections.LIFETIME).get(uuid);
        if (!cache.evict(uuid)) {
            return false;
        }
        evictions++;
        if (lifetime != null) {
            onLifetimeEvicted.accept(lifetime);
        }
        return true;
    }

}
