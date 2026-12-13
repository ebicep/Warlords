package com.ebicep.warlords.leaderboards;

import com.ebicep.warlords.database.repositories.events.pojos.GameEvents;
import com.ebicep.warlords.database.repositories.player.pojos.cache.support.HeadlessDatabasePlayers;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import org.bson.Document;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class EventLeaderboardsTest {

    private static final long START = 1_700_000_000L;

    @Test
    void boardsLeaveOutPlayersWhoHaveNotPlayed() {
        DatabasePlayer databasePlayer = HeadlessDatabasePlayers.newPlayerWithPve();
        for (GameEvents event : GameEvents.VALUES) {
            List<EventBoard> boards = event.getLeaderboards(START);
            assertFalse(boards.isEmpty(), event.name);
            for (EventBoard board : boards) {
                assertNull(EventLeaderboards.row(board, databasePlayer), event.name + " " + board.subtitle());
            }
        }
    }

    /**
     * Holograms are named by subtitle, so a repeat would replace the other board.
     */
    @Test
    void anEventsBoardsHaveDifferentSubtitles() {
        for (GameEvents event : GameEvents.VALUES) {
            Set<String> subtitles = new HashSet<>();
            event.getLeaderboards(START).forEach(board -> assertTrue(subtitles.add(board.subtitle()), event.name + " " + board.subtitle()));
        }
    }

    @Test
    void timesRoundDownAndAZeroTimeIsLeftOff() {
        DatabasePlayer databasePlayer = HeadlessDatabasePlayers.newPlayerWithPve();
        databasePlayer.setPermissions(List.of());
        EventBoard won = new EventBoard("Fastest Win", "Won", null, player -> -1230L, GameLeaderboardModel.Format.DURATION);
        EventBoard notWon = new EventBoard("Fastest Win", "Not won", null, player -> -0L, GameLeaderboardModel.Format.DURATION);
        assertEquals("01:01", EventLeaderboards.row(won, databasePlayer).text());
        assertNull(EventLeaderboards.row(notWon, databasePlayer));
    }

    @Test
    void boardQueriesReadTheStatsTheyLookFor() {
        for (GameEvents event : GameEvents.VALUES) {
            String statsPath = event.getPlayersQuery(START).getQueryObject().keySet().iterator().next();
            Document fields = event.getLeaderboardPlayersQuery(START).getFieldsObject();
            assertEquals(Set.of("uuid", "name", "permissions", statsPath), fields.keySet(), event.name);
        }
    }

}
