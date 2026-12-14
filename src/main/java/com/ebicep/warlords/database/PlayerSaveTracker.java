package com.ebicep.warlords.database;

import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which players have changes that aren't in the database yet, from being queued until their save succeeds.
 * <p>
 * Only one save per player and collection runs at a time, so an older save can't finish after a newer one and overwrite it.
 */
final class PlayerSaveTracker {

    private final ConcurrentHashMap<Key, Entry> entries = new ConcurrentHashMap<>();

    void queue(DatabasePlayer player, PlayersCollections collection) {
        if (player.getUuid() == null) {
            return; // mobs share a player that is never saved
        }
        entries.compute(new Key(collection, player.getUuid()), (key, entry) -> new Entry(player, entry != null && entry.saving));
    }

    /**
     * Starts saving everyone queued, except those whose last save is still running. Each one returned has to be given to
     * {@link #finish} once its save ends.
     */
    List<Save> startSaves() {
        List<Save> saves = new ArrayList<>();
        for (Key key : entries.keySet()) {
            entries.computeIfPresent(key, (k, entry) -> {
                if (entry.queued == null || entry.saving) {
                    return entry;
                }
                saves.add(new Save(key, entry.queued));
                return new Entry(null, true);
            });
        }
        return saves;
    }

    /**
     * @param saved false to queue the player again
     */
    void finish(Save save, boolean saved) {
        entries.computeIfPresent(save.key, (key, entry) -> {
            if (entry.queued != null) {
                return new Entry(entry.queued, false);
            }
            return saved ? null : new Entry(save.player, false);
        });
    }

    /**
     * Forgets everyone queued in the collection. Saves already running carry on.
     */
    void clearQueue(PlayersCollections collection) {
        for (Key key : entries.keySet()) {
            if (key.collection == collection) {
                entries.computeIfPresent(key, (k, entry) -> entry.saving ? new Entry(null, true) : null);
            }
        }
    }

    boolean isPending(UUID uuid, PlayersCollections collection) {
        return entries.containsKey(new Key(collection, uuid));
    }

    boolean isEmpty() {
        return entries.isEmpty();
    }

    boolean isSaving() {
        return entries.values().stream().anyMatch(Entry::saving);
    }

    /**
     * @return how many players are queued or being saved
     */
    int pendingCount() {
        return entries.size();
    }

    int queuedCount(PlayersCollections collection) {
        return (int) entries.entrySet().stream().filter(e -> e.getKey().collection == collection && e.getValue().queued != null).count();
    }

    int savingCount(PlayersCollections collection) {
        return (int) entries.entrySet().stream().filter(e -> e.getKey().collection == collection && e.getValue().saving).count();
    }

    private record Key(PlayersCollections collection, UUID uuid) {
    }

    private record Entry(@Nullable DatabasePlayer queued, boolean saving) {
    }

    record Save(Key key, DatabasePlayer player) {

        PlayersCollections collection() {
            return key.collection;
        }
    }

}
