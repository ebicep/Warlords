package com.ebicep.warlords.database.repositories.timings.pojos;

import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.database.DatabaseManager;
import com.ebicep.warlords.database.DatabaseUpdater;
import com.ebicep.warlords.database.repositories.illusionvendor.pojos.IllusionVendorWeeklyShop;
import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.game.option.pve.darkdescent.DarkDescentLeaderboard;
import com.ebicep.warlords.guilds.Guild;
import com.ebicep.warlords.guilds.GuildManager;
import com.ebicep.warlords.leaderboards.WeeklyExperienceAwards;
import com.ebicep.warlords.util.chat.ChatUtils;
import com.ebicep.warlords.util.java.DateUtil;
import com.mongodb.MongoCommandException;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import javax.annotation.Nullable;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

@Document(collection = "Timings")
public class DatabaseTiming {

    public static final AtomicBoolean RESET_MONTHLY = new AtomicBoolean(false);
    public static final AtomicBoolean RESET_WEEKLY = new AtomicBoolean(false);
    public static final AtomicBoolean RESET_DAILY = new AtomicBoolean(false);
    private static final int NAMESPACE_NOT_FOUND = 26;

    public static void checkTimings() {
        Instant now = Instant.now();
        checkTiming(Timing.MONTHLY, now, reset -> {
            if (reset) {
                RESET_MONTHLY.set(true);
                resetGuilds(Timing.MONTHLY);
            }
        });
        checkTiming(Timing.WEEKLY, now, reset -> {
            if (reset) {
                RESET_WEEKLY.set(true);
                resetGuilds(Timing.WEEKLY);
            }
            IllusionVendorWeeklyShop.loadWeeklyIllusionVendor();
        });
        checkTiming(Timing.DAILY, now, reset -> {
            if (reset) {
                RESET_DAILY.set(true);
                resetGuilds(Timing.DAILY);
            }
        });
    }

    /**
     * Saves the new period if one has started since the last reset.
     *
     * @param afterwards run on the main thread with whether it reset
     */
    private static void checkTiming(Timing type, Instant now, Consumer<Boolean> afterwards) {
        String title = type.name + " Stats";
        Warlords.newChain()
                .asyncFirst(() -> {
                    DatabaseTiming timing = DatabaseManager.timingsService.findByTitle(title);
                    if (timing == null) {
                        ChatUtils.MessageType.TIMINGS.sendMessage("Could not find " + title + " timing in database. Creating new timing.");
                        DatabaseManager.timingsService.create(new DatabaseTiming(title, type.resetPeriodStart(now), type));
                        return false;
                    }
                    Instant periodStart = type.dueReset(timing.getLastReset(), now);
                    if (periodStart == null) {
                        return false;
                    }
                    if (type == Timing.WEEKLY) {
                        DarkDescentLeaderboard.awardWeeklyRewards(timing.getLastReset());
                    }
                    //updating date to current
                    timing.setLastReset(periodStart);
                    DatabaseManager.timingsService.update(timing);
                    ChatUtils.MessageType.TIMINGS.sendMessage(type.name + " information reset");
                    return true;
                })
                .syncLast(afterwards::accept)
                .execute();
    }

    private static void resetGuilds(Timing type) {
        for (Guild guild : GuildManager.GUILDS) {
            guild.setCoins(type, 0);
            guild.setExperience(type, 0);
            guild.getPlayers().forEach(guildPlayer -> {
                if (type == Timing.DAILY) {
                    guildPlayer.setDailyCoinBonusReceived(false);
                    guildPlayer.setDailyCoinsConverted(0);
                }
                guildPlayer.setCoins(type, 0L);
                guildPlayer.setExperience(type, 0);
            });
            guild.queueUpdate();
        }
    }

    public Instant getLastReset() {
        return lastReset;
    }

    public void setLastReset(Instant lastReset) {
        this.lastReset = lastReset;
    }

    public Timing getTiming() {
        return timing;
    }

    /**
     * Archives and clears the daily, weekly and monthly player stats whose reset {@link #checkTimings()} flagged. Call on
     * the main thread.
     */
    public static void resetPlayerStats() {
        if (RESET_MONTHLY.getAndSet(false)) {
            resetPlayerStats(PlayersCollections.MONTHLY, null);
        }
        if (RESET_WEEKLY.getAndSet(false)) {
            resetPlayerStats(PlayersCollections.WEEKLY, WeeklyExperienceAwards.currentAwardId());
        }
        if (RESET_DAILY.getAndSet(false)) {
            resetPlayerStats(PlayersCollections.DAILY, null);
        }
        // finishes a payout a restart interrupted; one a reset just saved is paid by that reset, and paying twice is guarded
        WeeklyExperienceAwards.grant(WeeklyExperienceAwards.currentAwardId());
    }

    /**
     * @param weeklyAwardId the weekly experience award to rank before and pay after the reset, null for the other collections
     */
    private static void resetPlayerStats(PlayersCollections collection, @Nullable String weeklyAwardId) {
        Warlords.newChain()
                .asyncFirst(() -> {
                    if (weeklyAwardId != null) {
                        // the stats are about to be archived, so rank them now. a failure doesn't stop the reset
                        WeeklyExperienceAwards.rankAndSave(weeklyAwardId);
                    }
                    try {
                        archive(collection);
                        ChatUtils.MessageType.TIMINGS.sendMessage("Stored previous " + collection.name.toLowerCase() + " stats and reset current " + collection.name.toLowerCase() + " stats");
                        return true;
                    } catch (Exception e) {
                        ChatUtils.MessageType.TIMINGS.sendErrorMessage("Error clearing " + collection.name.toLowerCase() + " collection");
                        ChatUtils.MessageType.TIMINGS.sendErrorMessage(e);
                        return false;
                    }
                })
                .syncLast(archived -> {
                    // without the archive, what is cached still matches what is stored
                    if (!archived) {
                        return;
                    }
                    DatabaseManager.PLAYER_CACHE.clear(collection);
                    DatabaseUpdater.clearQueue(collection);
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        // Intentional direct .put() after clear(): force-replace stale persisted rows; do not use cachePlayer()
                        DatabaseManager.CACHED_PLAYERS.get(collection).put(player.getUniqueId(), new DatabasePlayer(player.getUniqueId(), player.getName()));
                    }
                    if (weeklyAwardId != null) {
                        WeeklyExperienceAwards.grant(weeklyAwardId);
                    }
                })
                .execute();
    }

    private static void archive(PlayersCollections collection) {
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
        DatabaseManager.playerService.deleteAll(collection);
    }

    private static boolean isNamespaceNotFound(Throwable throwable) {
        for (Throwable cause = throwable; cause != null; cause = cause.getCause()) {
            if (cause instanceof MongoCommandException commandException && commandException.getErrorCode() == NAMESPACE_NOT_FOUND) {
                return true;
            }
        }
        return false;
    }

    @Id
    protected String id;
    private String title;
    @Field("last_reset")
    private Instant lastReset = DateUtil.getResetDateToday();
    @Field("timing")
    private Timing timing;

    public DatabaseTiming() {
    }

    public DatabaseTiming(String title, Timing timing) {
        this.title = title;
        this.timing = timing;
    }

    public DatabaseTiming(String title, Instant lastReset, Timing timing) {
        this.title = title;
        this.lastReset = lastReset;
        this.timing = timing;
    }

    @Override
    public String toString() {
        return "DatabaseTiming{" +
                "title='" + title + '\'' +
                ", timing=" + timing +
                '}';
    }

    public String getTitle() {
        return title;
    }

}
