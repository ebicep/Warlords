package com.ebicep.warlords.database;

import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.cache.support.HeadlessDatabasePlayers;
import com.ebicep.warlords.database.repositories.player.pojos.cache.support.TestReflection;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayerCacheTest {

    private static final PlayersCollections LIFETIME = PlayersCollections.LIFETIME;

    private final UUID uuid = UUID.randomUUID();
    private final PlayerSaveTracker saves = new PlayerSaveTracker();
    private final PlayerCache cache = new PlayerCache(saves, System::nanoTime);

    @Test
    void loadedPlayerReplacesAStubButNotAnotherLoadedPlayer() {
        DatabasePlayer stub = player(null);
        DatabasePlayer loaded = player("1");
        assertSame(stub, cache.cache(LIFETIME, stub));
        assertSame(loaded, cache.cache(LIFETIME, loaded));
        assertSame(loaded, cache.cache(LIFETIME, player("1")));
        assertSame(loaded, cache.cache(LIFETIME, player(null)));
        assertSame(loaded, loaded.getPveStats().getDatabasePlayer());
    }

    @Test
    void evictedPlayerStillHeldComesBackAsTheSameObject() {
        DatabasePlayer held = cache.cache(LIFETIME, player("1"));
        assertTrue(cache.evict(uuid));
        assertFalse(cache.players().get(LIFETIME).containsKey(uuid));
        assertSame(held, cache.cache(LIFETIME, player("1")));

        assertTrue(cache.evict(uuid));
        assertSame(held, cache.get(uuid, LIFETIME));
        assertSame(held, cache.players().get(LIFETIME).get(uuid));
    }

    @Test
    void savingAnEvictedPlayerPutsItBack() {
        DatabasePlayer held = cache.cache(LIFETIME, player("1"));
        cache.evict(uuid);
        cache.queueSave(held, LIFETIME);
        assertSame(held, cache.players().get(LIFETIME).get(uuid));
        assertSame(held, saves.startSaves().getFirst().player());
    }

    @Test
    void savingAPlayerThatWasNeverCachedDoesNotCacheIt() {
        cache.queueSave(player("1"), LIFETIME);
        assertNull(cache.get(uuid, LIFETIME));
        assertTrue(saves.isPending(uuid, LIFETIME));
    }

    @Test
    void notEvictedUntilSavesSucceed() {
        DatabasePlayer player = cache.cache(LIFETIME, player("1"));
        cache.queueSave(player, LIFETIME);
        assertFalse(cache.evict(uuid));
        PlayerSaveTracker.Save save = saves.startSaves().getFirst();
        assertFalse(cache.evict(uuid));
        saves.finish(save, false);
        assertFalse(cache.evict(uuid));
        saves.finish(saves.startSaves().getFirst(), true);
        assertTrue(cache.evict(uuid));
    }

    @Test
    void saveInOneCollectionKeepsThePlayerInAll() {
        cache.cache(LIFETIME, player("1"));
        cache.queueSave(cache.cache(PlayersCollections.DAILY, player("2")), PlayersCollections.DAILY);
        assertFalse(cache.evict(uuid));
        assertNotNull(cache.get(uuid, LIFETIME));
    }

    @Test
    void notEvictedWhileAnythingLoads() {
        cache.cache(LIFETIME, player("1"));
        PlayerCache.Load first = cache.beginLoad();
        PlayerCache.Load second = cache.beginLoad();
        first.close();
        first.close();
        assertFalse(cache.evict(uuid));
        second.close();
        assertTrue(cache.evict(uuid));
    }

    @Test
    void discardedAndClearedPlayersDoNotComeBack() {
        DatabasePlayer old = cache.cache(LIFETIME, player("1"));
        assertTrue(cache.discard(uuid));
        DatabasePlayer fresh = player("1");
        assertSame(fresh, cache.cache(LIFETIME, fresh));
        assertNotSame(old, fresh);

        cache.evict(uuid);
        cache.clear(LIFETIME);
        assertNull(cache.get(uuid, LIFETIME));
    }

    private DatabasePlayer player(String id) {
        DatabasePlayer player = HeadlessDatabasePlayers.newPlayerWithPve();
        TestReflection.setField(player, "uuid", uuid);
        TestReflection.setField(player, "id", id);
        return player;
    }

}
