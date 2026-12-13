package com.ebicep.warlords.database.repositories.timings.pojos;

import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.database.DatabaseManager;
import com.ebicep.warlords.database.repositories.illusionvendor.pojos.IllusionVendorWeeklyShop;
import com.ebicep.warlords.game.option.pve.darkdescent.DarkDescentLeaderboard;
import com.ebicep.warlords.guilds.Guild;
import com.ebicep.warlords.guilds.GuildManager;
import com.ebicep.warlords.util.chat.ChatUtils;
import com.ebicep.warlords.util.java.DateUtil;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

@Document(collection = "Timings")
public class DatabaseTiming {

    /**
     * Whether the weekly timing reset during this startup.
     */
    public static final AtomicBoolean RESET_WEEKLY = new AtomicBoolean(false);

    public static void checkTimings() {
        Instant now = Instant.now();
        checkTiming(Timing.MONTHLY, now, reset -> {
            if (reset) {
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
                resetGuilds(Timing.DAILY);
            }
        });
    }

    public static String title(Timing type) {
        return type.name + " Stats";
    }

    /**
     * Saves the new period if one has started since the last reset.
     *
     * @param afterwards run on the main thread with whether it reset
     */
    private static void checkTiming(Timing type, Instant now, Consumer<Boolean> afterwards) {
        String title = title(type);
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
                    timing.resetTo(periodStart);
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

    /**
     * Moves on to a new period, which the player stats then have to be cleared for.
     */
    public void resetTo(Instant periodStart) {
        // timings from before this was tracked are up to date as of their last reset
        if (playerStatsReset == null) {
            playerStatsReset = lastReset;
        }
        lastReset = periodStart;
    }

    public boolean isPlayerStatsResetOwed() {
        return playerStatsReset != null && playerStatsReset.isBefore(lastReset);
    }

    public void markPlayerStatsReset(Instant periodStart) {
        playerStatsReset = periodStart;
    }

    public Timing getTiming() {
        return timing;
    }

    @Id
    protected String id;
    private String title;
    @Field("last_reset")
    private Instant lastReset = DateUtil.getResetDateToday();
    @Field("timing")
    private Timing timing;
    /**
     * The period the player stats were last cleared for, null in timings from before this was tracked.
     */
    @Field("player_stats_reset")
    private Instant playerStatsReset;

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
        this.playerStatsReset = lastReset;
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
