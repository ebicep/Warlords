package com.ebicep.warlords.database.repositories.timings;

import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.database.DatabaseHealth;
import com.ebicep.warlords.database.DatabaseManager;
import com.ebicep.warlords.database.DatabaseUpdater;
import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.database.repositories.timings.pojos.DatabaseTiming;
import com.ebicep.warlords.database.repositories.timings.pojos.Timing;
import com.ebicep.warlords.leaderboards.WeeklyExperienceAwards;
import com.ebicep.warlords.util.chat.ChatUtils;
import com.mongodb.MongoCommandException;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import javax.annotation.Nullable;
import java.time.Instant;

/**
 * Clears one collection's daily, weekly or monthly player stats while its timing says that's still owed: rank (weekly),
 * archive, recreate and save the date, then on the main thread clear the cache and pay. A failed step is retried, and
 * since what's owed is stored, a restart picks it up too.
 */
public final class PlayerStatsReset {

    static final int MAX_ATTEMPTS = 10;
    private static final int RETRY_SECONDS = 30;
    private static final int NAMESPACE_NOT_FOUND = 26;

    /**
     * The database side of a clear. Called off the main thread.
     */
    interface Store {

        @Nullable
        DatabaseTiming findTiming();

        void saveTiming(DatabaseTiming timing);

        boolean hasStatsCreatedBefore(Instant instant);

        /**
         * @return false if there are winners to save for the period and they couldn't be
         */
        boolean rankWinners(Instant period);

        void archive();

        void createCollection();
    }

    private record Result(boolean succeeded, @Nullable Instant period) {
    }

    private final Timing type;
    private final Store store;
    private boolean renameStarted;
    private boolean archived;
    private boolean cacheStale;
    private boolean unranked;

    PlayerStatsReset(Timing type, Store store) {
        this.type = type;
        this.store = store;
    }

    /**
     * Clears whatever player stats are owed a reset. Call on the main thread, after the timings have been checked.
     */
    public static void resetOwed() {
        reset(Timing.MONTHLY, PlayersCollections.MONTHLY);
        reset(Timing.WEEKLY, PlayersCollections.WEEKLY);
        reset(Timing.DAILY, PlayersCollections.DAILY);
        // finishes a payout a restart interrupted; one a reset just saved is paid by that reset, and paying twice is guarded
        WeeklyExperienceAwards.grant(WeeklyExperienceAwards.currentAwardId());
    }

    private static void reset(Timing type, PlayersCollections collection) {
        new PlayerStatsReset(type, new MongoStore(type, collection)).run(collection, 1);
    }

    /**
     * One attempt. Running it again after a failure, or in a new server, is safe.
     *
     * @param lastAttempt clears the stats even if the winners can't be ranked
     * @return the period cleared for, or null if nothing was owed
     * @throws RuntimeException if it has to be tried again
     */
    @Nullable
    Instant clear(boolean lastAttempt) {
        DatabaseTiming timing = store.findTiming();
        if (timing == null || !timing.isPlayerStatsResetOwed()) {
            return null;
        }
        Instant period = timing.getLastReset();
        if (!archived) {
            // only stats from before the period are archived. if all there is is newer, the archive was already made and
            // mustn't be replaced
            if (store.hasStatsCreatedBefore(period.minus(Timing.RESET_ALLOWANCE))) {
                boolean ranked = store.rankWinners(period);
                if (!ranked && !lastAttempt) {
                    throw new IllegalStateException("Could not rank the winners");
                }
                renameStarted = true;
                store.archive();
                unranked = !ranked;
                archived = true;
                cacheStale = true;
            } else if (renameStarted) {
                // an earlier rename went through even though it failed
                archived = true;
                cacheStale = true;
            }
        }
        store.createCollection();
        timing.markPlayerStatsReset(period);
        store.saveTiming(timing);
        return period;
    }

    /**
     * @return true once after the stats have been archived, when what's cached of them has to be dropped, whether or not
     * the rest of the attempt succeeded
     */
    boolean takeCacheStale() {
        boolean stale = cacheStale;
        cacheStale = false;
        return stale;
    }

    /**
     * @return true if the stats were archived without ranking them
     */
    boolean isUnranked() {
        return unranked;
    }

    private void run(PlayersCollections collection, int attempt) {
        String name = collection.name.toLowerCase();
        Warlords.newChain()
                .asyncFirst(() -> {
                    try {
                        if (!DatabaseHealth.isOperational()) {
                            throw new IllegalStateException("The database is unavailable");
                        }
                        return new Result(true, clear(attempt == MAX_ATTEMPTS));
                    } catch (Exception e) {
                        ChatUtils.MessageType.TIMINGS.sendErrorMessage("Error clearing " + name + " stats, attempt " + attempt + " of " + MAX_ATTEMPTS);
                        ChatUtils.MessageType.TIMINGS.sendErrorMessage(e);
                        return new Result(false, null);
                    }
                })
                .syncLast(result -> {
                    // scheduled first, so nothing below can lose the retry
                    if (!result.succeeded()) {
                        if (attempt < MAX_ATTEMPTS) {
                            Bukkit.getScheduler().runTaskLater(Warlords.getInstance(), () -> run(collection, attempt + 1), 20L * RETRY_SECONDS);
                        } else {
                            ChatUtils.MessageType.TIMINGS.sendErrorMessage("Giving up on clearing " + name + " stats until the next restart");
                        }
                    }
                    if (takeCacheStale()) {
                        resetCache(collection);
                        ChatUtils.MessageType.TIMINGS.sendMessage("Stored previous " + name + " stats");
                        if (isUnranked()) {
                            ChatUtils.MessageType.TIMINGS.sendErrorMessage("The weekly winners were not ranked, the stats are in " + collection.collectionName + "_Previous");
                        }
                    }
                    if (result.period() != null && collection == PlayersCollections.WEEKLY) {
                        WeeklyExperienceAwards.grant(WeeklyExperienceAwards.awardId(result.period()));
                    }
                })
                .execute();
    }

    private static void resetCache(PlayersCollections collection) {
        DatabaseManager.PLAYER_CACHE.clear(collection);
        DatabaseUpdater.clearQueue(collection);
        for (Player player : Bukkit.getOnlinePlayers()) {
            // Intentional direct .put() after clear(): force-replace stale persisted rows; do not use cachePlayer()
            DatabaseManager.CACHED_PLAYERS.get(collection).put(player.getUniqueId(), new DatabasePlayer(player.getUniqueId(), player.getName()));
        }
    }

    private record MongoStore(Timing type, PlayersCollections collection) implements Store {

        @Override
        public DatabaseTiming findTiming() {
            return DatabaseManager.timingsService.findByTitle(DatabaseTiming.title(type));
        }

        @Override
        public void saveTiming(DatabaseTiming timing) {
            DatabaseManager.timingsService.update(timing);
        }

        @Override
        public boolean hasStatsCreatedBefore(Instant instant) {
            return DatabaseManager.playerService.hasPlayersCreatedBefore(instant, collection);
        }

        @Override
        public boolean rankWinners(Instant period) {
            return collection != PlayersCollections.WEEKLY || WeeklyExperienceAwards.rankAndSave(WeeklyExperienceAwards.awardId(period));
        }

        @Override
        public void archive() {
            try {
                DatabaseManager.playerService.renameCollection(
                        collection.collectionName,
                        collection.collectionName + "_Previous",
                        true
                );
            } catch (Exception e) {
                // nothing to archive if the collection doesn't exist
                if (!isNamespaceNotFound(e)) {
                    throw e;
                }
            }
        }

        @Override
        public void createCollection() {
            // creates it if the archive moved it, and leaves anything saved since in place
            DatabaseManager.playerService.ensureIndexes(collection);
        }

        private static boolean isNamespaceNotFound(Throwable throwable) {
            for (Throwable cause = throwable; cause != null; cause = cause.getCause()) {
                if (cause instanceof MongoCommandException commandException && commandException.getErrorCode() == NAMESPACE_NOT_FOUND) {
                    return true;
                }
            }
            return false;
        }
    }

}
