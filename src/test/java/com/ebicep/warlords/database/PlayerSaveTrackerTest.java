package com.ebicep.warlords.database;

import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.cache.support.HeadlessDatabasePlayers;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class PlayerSaveTrackerTest {

    private static final PlayersCollections LIFETIME = PlayersCollections.LIFETIME;

    private final PlayerSaveTracker tracker = new PlayerSaveTracker();
    private final DatabasePlayer player = HeadlessDatabasePlayers.newPlayer();

    @Test
    void pendingUntilTheSaveSucceeds() {
        tracker.queue(player, LIFETIME);
        assertTrue(tracker.isPending(player.getUuid(), LIFETIME));
        assertFalse(tracker.isPending(player.getUuid(), PlayersCollections.DAILY));
        PlayerSaveTracker.Save save = tracker.startSaves().getFirst();
        assertTrue(tracker.isPending(player.getUuid(), LIFETIME));
        tracker.finish(save, true);
        assertTrue(tracker.isEmpty());
    }

    @Test
    void failedSaveIsQueuedAgain() {
        tracker.queue(player, LIFETIME);
        tracker.finish(tracker.startSaves().getFirst(), false);
        List<PlayerSaveTracker.Save> retry = tracker.startSaves();
        assertEquals(1, retry.size());
        assertSame(player, retry.getFirst().player());
    }

    @Test
    void changeDuringASaveWaitsForItThenSavesAgain() {
        tracker.queue(player, LIFETIME);
        PlayerSaveTracker.Save first = tracker.startSaves().getFirst();
        tracker.queue(player, LIFETIME);
        assertTrue(tracker.startSaves().isEmpty());
        tracker.finish(first, true);
        assertEquals(1, tracker.startSaves().size());
    }

    @Test
    void clearingTheQueueKeepsRunningSaves() {
        tracker.queue(player, LIFETIME);
        PlayerSaveTracker.Save save = tracker.startSaves().getFirst();
        tracker.queue(player, LIFETIME);
        tracker.queue(player, PlayersCollections.DAILY);
        tracker.clearQueue(LIFETIME);
        assertTrue(tracker.isPending(player.getUuid(), LIFETIME));
        tracker.finish(save, true);
        assertFalse(tracker.isPending(player.getUuid(), LIFETIME));
        assertTrue(tracker.isPending(player.getUuid(), PlayersCollections.DAILY));
    }

    @Test
    void everyChangeIsSavedWhileQueueingAndSavingAtOnce() throws Exception {
        AtomicInteger value = new AtomicInteger();
        AtomicInteger stored = new AtomicInteger();
        AtomicInteger running = new AtomicInteger();
        AtomicInteger overlaps = new AtomicInteger();
        try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
            List<Future<?>> writers = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                writers.add(executor.submit(() -> {
                    for (int j = 0; j < 5_000; j++) {
                        value.incrementAndGet();
                        tracker.queue(player, LIFETIME);
                    }
                }));
            }
            List<Future<?>> savers = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                savers.add(executor.submit(() -> {
                    while (writers.stream().anyMatch(writer -> !writer.isDone()) || !tracker.isEmpty()) {
                        for (PlayerSaveTracker.Save save : tracker.startSaves()) {
                            if (running.incrementAndGet() > 1) {
                                overlaps.incrementAndGet();
                            }
                            stored.set(value.get());
                            running.decrementAndGet();
                            tracker.finish(save, true);
                        }
                    }
                }));
            }
            for (Future<?> future : writers) {
                future.get();
            }
            for (Future<?> future : savers) {
                future.get();
            }
        }
        assertEquals(20_000, stored.get());
        assertEquals(0, overlaps.get());
    }

}
