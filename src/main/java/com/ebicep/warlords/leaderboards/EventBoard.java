package com.ebicep.warlords.leaderboards;

import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import org.bukkit.Location;

import javax.annotation.Nullable;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * A game event's board and how players are ranked on it, highest value first.
 *
 * @param subtitle also what tells an event's boards apart
 * @param text     how a player's value is shown
 * @param excluded players to leave off, or null to rank everyone
 */
public record EventBoard(
        String title,
        String subtitle,
        Location location,
        Function<DatabasePlayer, Number> value,
        Function<DatabasePlayer, String> text,
        @Nullable Predicate<DatabasePlayer> excluded
) {

    public EventBoard(
            String title,
            String subtitle,
            Location location,
            Function<DatabasePlayer, Number> value,
            Function<DatabasePlayer, String> text
    ) {
        this(title, subtitle, location, value, text, null);
    }

}
