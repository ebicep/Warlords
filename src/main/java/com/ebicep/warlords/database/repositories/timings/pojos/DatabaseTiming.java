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
import java.time.temporal.ChronoUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@Document(collection = "Timings")
public class DatabaseTiming {

    public static final AtomicBoolean RESET_MONTHLY = new AtomicBoolean(false);
    public static final AtomicBoolean RESET_WEEKLY = new AtomicBoolean(false);
    public static final AtomicBoolean RESET_DAILY = new AtomicBoolean(false);
    private static final int NAMESPACE_NOT_FOUND = 26;

    public static void checkTimings() {
        Instant currentDate = Instant.now();
        //MONTHLY
        Warlords.newChain()
                .asyncFirst(() -> DatabaseManager.timingsService.findByTitle("Monthly Stats"))
                .async(timing -> {
                    if (timing == null) {
                        ChatUtils.MessageType.TIMINGS.sendMessage("Could not find Monthly Stats timing in database. Creating new timing.");
                        DatabaseManager.timingsService.create(new DatabaseTiming("Monthly Stats", DateUtil.getResetDateCurrentMonth(), Timing.MONTHLY));
                    } else {
                        Instant currentMonthStart = DateUtil.getResetDateCurrentMonth();
                        if (currentMonthStart.isAfter(timing.getLastReset())) {
                            //updating date to current
                            timing.setLastReset(currentMonthStart);
                            DatabaseManager.timingsService.update(timing);
                            ChatUtils.MessageType.TIMINGS.sendMessage("Monthly information reset");
                            return true;
                        }
                    }
                    return false;
                })
                .syncLast((reset) -> {
                    if (reset) {
                        RESET_MONTHLY.set(true);
                        //guilds
                        for (Guild guild : GuildManager.GUILDS) {
                            guild.setCoins(Timing.MONTHLY, 0);
                            guild.setExperience(Timing.MONTHLY, 0);
                            guild.getPlayers().forEach(guildPlayer -> {
                                guildPlayer.setCoins(Timing.MONTHLY, 0L);
                                guildPlayer.setExperience(Timing.MONTHLY, 0);
                            });
                            guild.queueUpdate();
                        }
                    }
                })
                .execute();
        //WEEKLY
        Warlords.newChain()
                .asyncFirst(() -> DatabaseManager.timingsService.findByTitle("Weekly Stats"))
                .async(timing -> {
                    if (timing == null) {
                        ChatUtils.MessageType.TIMINGS.sendMessage("Could not find Weekly Stats timing in database. Creating new timing.");
                        DatabaseManager.timingsService.create(new DatabaseTiming("Weekly Stats", DateUtil.getResetDateCurrentWeek(), Timing.WEEKLY));
                    } else {
                        long minutesBetween = ChronoUnit.MINUTES.between(timing.getLastReset(), currentDate);
                        ChatUtils.MessageType.TIMINGS.sendMessage("Weekly Reset Time Minute: " + minutesBetween + " > " + (timing.getTiming().minuteDuration - 30));
                        //30 min buffer so reset fires on the 10 UTC restart
                        if (minutesBetween > 0 && minutesBetween > timing.getTiming().minuteDuration - 30) {
                            DarkDescentLeaderboard.awardWeeklyRewards(timing.getLastReset());
                            //updating date to current
                            timing.setLastReset(DateUtil.getResetDateCurrentWeek());
                            DatabaseManager.timingsService.update(timing);
                            ChatUtils.MessageType.TIMINGS.sendMessage("Weekly information reset");
                            return true;
                        }
                    }
                    return false;
                })
                .syncLast((reset) -> {
                    if (reset) {
                        RESET_WEEKLY.set(true);
                        //guilds
                        for (Guild guild : GuildManager.GUILDS) {
                            guild.setCoins(Timing.WEEKLY, 0);
                            guild.setExperience(Timing.WEEKLY, 0);
                            guild.getPlayers().forEach(guildPlayer -> {
                                guildPlayer.setCoins(Timing.WEEKLY, 0L);
                                guildPlayer.setExperience(Timing.WEEKLY, 0);
                            });
                            guild.queueUpdate();
                        }
                    }

                    IllusionVendorWeeklyShop.loadWeeklyIllusionVendor();
                })
                .execute();
        //DAILY
        Warlords.newChain()
                .asyncFirst(() -> DatabaseManager.timingsService.findByTitle("Daily Stats"))
                .async(timing -> {
                    if (timing == null) {
                        ChatUtils.MessageType.TIMINGS.sendMessage("Could not find Daily Stats timing in database. Creating new timing.");
                        DatabaseManager.timingsService.create(new DatabaseTiming("Daily Stats", DateUtil.getResetDateToday(), Timing.DAILY));
                    } else {
                        long minutesBetween = ChronoUnit.MINUTES.between(timing.getLastReset(), currentDate);
                        ChatUtils.MessageType.TIMINGS.sendMessage("Daily Reset Time Minute: " + minutesBetween + " > " + (timing.getTiming().minuteDuration - 10));
                        //10 min buffer so reset fires on the 10 UTC restart
                        if (minutesBetween > 0 && minutesBetween > timing.getTiming().minuteDuration - 10) {
                            //updating date to current
                            timing.setLastReset(DateUtil.getResetDateToday());
                            DatabaseManager.timingsService.update(timing);
                            ChatUtils.MessageType.TIMINGS.sendMessage("Daily information reset");
                            return true;
                        }
                    }
                    return false;
                })
                .syncLast((reset) -> {
                    if (reset) {
                        RESET_DAILY.set(true);
                        //guilds
                        for (Guild guild : GuildManager.GUILDS) {
                            guild.setCoins(Timing.DAILY, 0);
                            guild.setExperience(Timing.DAILY, 0);
                            guild.getPlayers().forEach(guildPlayer -> {
                                guildPlayer.setDailyCoinBonusReceived(false);
                                guildPlayer.setDailyCoinsConverted(0);
                                guildPlayer.setCoins(Timing.DAILY, 0L);
                                guildPlayer.setExperience(Timing.DAILY, 0);
                            });
                            guild.queueUpdate();
                        }
                    }
                })
                .execute();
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
