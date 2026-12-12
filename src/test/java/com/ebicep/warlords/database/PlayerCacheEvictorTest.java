package com.ebicep.warlords.database;

import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.cache.support.HeadlessDatabasePlayers;
import com.ebicep.warlords.database.repositories.player.pojos.cache.support.TestReflection;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class PlayerCacheEvictorTest {

    private static final PlayersCollections LIFETIME = PlayersCollections.LIFETIME;
    private static final long KEEP = PlayerCacheEvictor.KEEP_AFTER_USE.toNanos();

    private final UUID uuid = UUID.randomUUID();
    private final AtomicLong clock = new AtomicLong();
    private final AtomicBoolean active = new AtomicBoolean(true);
    private final Set<UUID> inUse = new HashSet<>();
    private final List<DatabasePlayer> evicted = new ArrayList<>();
    private final PlayerSaveTracker saves = new PlayerSaveTracker();
    private final PlayerCache cache = new PlayerCache(saves, clock::get);
    private final PlayerCacheEvictor evictor = new PlayerCacheEvictor(cache, active::get, () -> inUse, evicted::add);

    @Test
    void savedOnceMoreThenEvicted() {
        DatabasePlayer player = cache.cache(LIFETIME, player(uuid, "1", 0));
        clock.addAndGet(KEEP - 1);
        evictor.sweep();
        assertTrue(saves.isEmpty());

        clock.addAndGet(1);
        evictor.sweep();
        assertTrue(saves.isPending(uuid, LIFETIME));
        evictor.sweep();
        assertTrue(isCached(uuid));

        finishSaves();
        evictor.sweep();
        assertFalse(isCached(uuid));
        assertEquals(List.of(player), evicted);
        assertEquals(1, evictor.evictions());
    }

    @Test
    void useAfterTheFinalSaveStartsTheWaitAgain() {
        cache.cache(LIFETIME, player(uuid, "1", 0));
        clock.addAndGet(KEEP);
        evictor.sweep();
        finishSaves();
        cache.get(uuid, LIFETIME);
        evictor.sweep();
        assertTrue(isCached(uuid));
        clock.addAndGet(KEEP);
        evictor.sweep();
        assertTrue(isCached(uuid));
        assertTrue(saves.isPending(uuid, LIFETIME));
    }

    @Test
    void playersInUseStayForTheFullTimeAfterwards() {
        cache.cache(LIFETIME, player(uuid, "1", 0));
        inUse.add(uuid);
        clock.addAndGet(KEEP * 3);
        evictor.sweep();
        inUse.clear();
        evictor.sweep();
        assertTrue(saves.isEmpty());
        assertTrue(isCached(uuid));
    }

    @Test
    void nothingHappensWhileInactive() {
        cache.cache(LIFETIME, player(uuid, "1", 0));
        active.set(false);
        clock.addAndGet(KEEP);
        evictor.sweep();
        assertTrue(saves.isEmpty());
        active.set(true);
        evictor.sweep();
        finishSaves();
        active.set(false);
        evictor.sweep();
        assertTrue(isCached(uuid));
        active.set(true);
        evictor.sweep();
        assertFalse(isCached(uuid));
    }

    @Test
    void runningLoadKeepsEveryone() {
        cache.cache(LIFETIME, player(uuid, "1", 0));
        clock.addAndGet(KEEP);
        evictor.sweep();
        finishSaves();
        try (PlayerCache.Load ignored = cache.beginLoad()) {
            evictor.sweep();
            assertTrue(isCached(uuid));
        }
        evictor.sweep();
        assertFalse(isCached(uuid));
    }

    @Test
    void playersNeverInTheDatabaseAreDroppedWithoutSaving() {
        cache.cache(LIFETIME, player(uuid, null, 0));
        clock.addAndGet(KEEP);
        evictor.sweep();
        assertTrue(saves.isEmpty());
        evictor.sweep();
        assertFalse(isCached(uuid));
    }

    @Test
    void playersPutStraightIntoTheMapWaitFromWhenFirstSeen() {
        clock.set(KEEP * 5);
        cache.players().get(LIFETIME).put(uuid, player(uuid, "1", 0));
        evictor.sweep();
        assertTrue(saves.isEmpty());
        clock.addAndGet(KEEP);
        evictor.sweep();
        assertTrue(saves.isPending(uuid, LIFETIME));
    }

    @Test
    void limitedPerSweepAndBlockedPlayersDoNotCount() {
        int limit = PlayerCacheEvictor.PLAYERS_PER_SWEEP;
        List<UUID> uuids = new ArrayList<>();
        for (int i = 0; i < limit * 2; i++) {
            uuids.add(UUID.randomUUID());
            cache.cache(LIFETIME, player(uuids.get(i), "1", 0));
        }
        clock.addAndGet(KEEP);
        evictor.sweep();
        assertEquals(limit, saves.pendingCount());
        evictor.sweep();
        assertEquals(limit * 2, saves.pendingCount());
        finishSaves();
        evictor.sweep();
        assertEquals(limit, cache.players().get(LIFETIME).size());
    }

    /**
     * One thread changes players and sweeps like the main thread does, while others load and save them.
     */
    @Test
    void noChangeIsLostWhileLoadingSavingAndEvictingAtOnce() throws Exception {
        List<UUID> uuids = new ArrayList<>();
        Map<UUID, Integer> database = new ConcurrentHashMap<>();
        Map<UUID, Integer> expected = new HashMap<>();
        for (int i = 0; i < 8; i++) {
            UUID id = UUID.randomUUID();
            uuids.add(id);
            database.put(id, 0);
            expected.put(id, 0);
        }
        AtomicBoolean done = new AtomicBoolean();
        try (ExecutorService executor = Executors.newFixedThreadPool(6)) {
            List<Future<?>> workers = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                workers.add(executor.submit(() -> {
                    while (!done.get()) {
                        UUID id = uuids.get(ThreadLocalRandom.current().nextInt(uuids.size()));
                        try (PlayerCache.Load ignored = cache.beginLoad()) {
                            DatabasePlayer loaded = player(id, "1", database.get(id));
                            Thread.yield();
                            cache.cache(LIFETIME, loaded);
                        }
                        Thread.sleep(5);
                    }
                    return null;
                }));
                workers.add(executor.submit(() -> {
                    while (!done.get() || !saves.isEmpty()) {
                        for (PlayerSaveTracker.Save save : saves.startSaves()) {
                            UUID id = save.player().getUuid();
                            DatabasePlayer cached = cache.players().get(LIFETIME).get(id);
                            int value = value(cached != null ? cached : save.player());
                            Thread.yield();
                            boolean saved = ThreadLocalRandom.current().nextInt(5) != 0;
                            if (saved) {
                                database.put(id, value);
                            }
                            saves.finish(save, saved);
                        }
                        Thread.yield();
                    }
                    return null;
                }));
            }
            DatabasePlayer held = null;
            Random random = new Random(1);
            long end = System.nanoTime() + 20_000_000_000L;
            int collectedAt = 0;
            while (evictor.evictions() < 300 && System.nanoTime() < end) {
                if (cache.cachedPlayers().isEmpty()) {
                    Thread.sleep(1);
                    continue;
                }
                for (int i = 0; i < 10; i++) {
                    UUID id = uuids.get(random.nextInt(uuids.size()));
                    DatabasePlayer player = random.nextInt(4) == 0 && held != null ? held : cache.get(id, LIFETIME);
                    if (player != null) {
                        player.setName(String.valueOf(value(player) + 1));
                        cache.queueSave(player, LIFETIME);
                        expected.merge(player.getUuid(), 1, Integer::sum);
                        held = player;
                    }
                    evictor.sweep();
                }
                if (random.nextInt(5) == 0) {
                    held = null;
                }
                if (evictor.evictions() >= collectedAt + 10) {
                    collectedAt = evictor.evictions();
                    System.gc(); // so that evicted players are really gone
                }
                // long enough unused for a final save and eviction, while loads and earlier saves still run
                clock.addAndGet(KEEP);
                for (int i = 0; i < 2_000 && !cache.cachedPlayers().isEmpty(); i++) {
                    evictor.sweep();
                    Thread.yield();
                }
            }
            done.set(true);
            for (Future<?> worker : workers) {
                worker.get();
            }
        }
        assertEquals(expected, database);
        assertTrue(evictor.evictions() >= 300, "only " + evictor.evictions() + " evictions");
    }

    private boolean isCached(UUID uuid) {
        return cache.players().get(LIFETIME).containsKey(uuid);
    }

    private void finishSaves() {
        saves.startSaves().forEach(save -> saves.finish(save, true));
    }

    private static int value(DatabasePlayer player) {
        return Integer.parseInt(player.getName());
    }

    private static DatabasePlayer player(UUID uuid, String id, int value) {
        DatabasePlayer player = HeadlessDatabasePlayers.newPlayerWithPve();
        TestReflection.setField(player, "uuid", uuid);
        TestReflection.setField(player, "id", id);
        player.setName(String.valueOf(value));
        return player;
    }

}
