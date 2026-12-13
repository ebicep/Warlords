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
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import javax.annotation.Nullable;
import java.time.Instant;

/**
 * Clears the daily, weekly and monthly player stats that their timings say are still owed a reset. The date they were
 * cleared for is only saved once they have been, so a clear that fails is tried again at the next restart.
 */
public final class PlayerStatsReset {

    private PlayerStatsReset() {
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
        Warlords.newChain()
                .asyncFirst(() -> clear(type, collection))
                .syncLast(period -> {
                    if (period == null) {
                        return;
                    }
                    resetCache(collection);
                    ChatUtils.MessageType.TIMINGS.sendMessage("Stored previous " + collection.name.toLowerCase() + " stats");
                    if (collection == PlayersCollections.WEEKLY) {
                        WeeklyExperienceAwards.grant(WeeklyExperienceAwards.awardId(period));
                    }
                })
                .execute();
    }

    /**
     * The database side of a reset. Blocks, so call it off the main thread.
     *
     * @return the period the stats were archived for, even if something failed after that, or null if they weren't
     */
    @Nullable
    private static Instant clear(Timing type, PlayersCollections collection) {
        String name = collection.name.toLowerCase();
        String previous = collection.collectionName + "_Previous";
        Instant archived = null;
        try {
            if (!DatabaseHealth.isOperational()) {
                ChatUtils.MessageType.TIMINGS.sendErrorMessage("The database is unavailable, clearing " + name + " stats is left for the next restart");
                return null;
            }
            DatabaseTiming timing = DatabaseManager.timingsService.findByTitle(DatabaseTiming.title(type));
            if (timing == null || !timing.isPlayerStatsResetOwed()) {
                return null;
            }
            Instant period = timing.getLastReset();
            // only archive stats from before the period. if all there is is newer, the archive was already made and a
            // second run mustn't replace it
            if (DatabaseManager.playerService.hasPlayersCreatedBefore(period.minus(Timing.RESET_ALLOWANCE), collection)) {
                boolean ranked = collection != PlayersCollections.WEEKLY || WeeklyExperienceAwards.rankAndSave(WeeklyExperienceAwards.awardId(period));
                DatabaseManager.playerService.renameCollection(collection.collectionName, previous, true);
                archived = period;
                if (!ranked) {
                    ChatUtils.MessageType.TIMINGS.sendErrorMessage("The weekly winners were not ranked, the stats are in " + previous);
                }
            }
            // recreates the collection if it was archived, and leaves anything saved since in place
            DatabaseManager.playerService.ensureIndexes(collection);
            timing.markPlayerStatsReset(period);
            DatabaseManager.timingsService.update(timing);
        } catch (Exception e) {
            ChatUtils.MessageType.TIMINGS.sendErrorMessage("Error clearing " + name + " stats, it will be tried again at the next restart");
            ChatUtils.MessageType.TIMINGS.sendErrorMessage(e);
        }
        return archived;
    }

    private static void resetCache(PlayersCollections collection) {
        DatabaseManager.PLAYER_CACHE.clear(collection);
        DatabaseUpdater.clearQueue(collection);
        for (Player player : Bukkit.getOnlinePlayers()) {
            // Intentional direct .put() after clear(): force-replace stale persisted rows; do not use cachePlayer()
            DatabaseManager.CACHED_PLAYERS.get(collection).put(player.getUniqueId(), new DatabasePlayer(player.getUniqueId(), player.getName()));
        }
    }

}
