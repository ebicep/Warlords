package com.ebicep.warlords.leaderboards;

import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.leaderboards.GameLeaderboardModel.Format;
import com.ebicep.warlords.util.java.StringUtils;
import org.bukkit.Location;

import java.util.function.Function;

/**
 * A game event's board and how players are ranked on it, highest value first.
 *
 * @param subtitle also what tells an event's boards apart
 * @param value    0 leaves a player off. Times are negated, so that the fastest is first
 * @param format   how a value is shown
 */
public record EventBoard(
        String title,
        String subtitle,
        Location location,
        Function<DatabasePlayer, Number> value,
        Format format
) {

    String text(double value) {
        // times are in ticks and, unlike on the game boards, round down
        return format == Format.DURATION
               ? StringUtils.formatTimeLeft((long) Math.abs(value) / 20)
               : GameLeaderboardSnapshot.formatValue(value, format);
    }

}
