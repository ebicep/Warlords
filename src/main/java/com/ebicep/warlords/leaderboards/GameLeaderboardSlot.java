package com.ebicep.warlords.leaderboards;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import javax.annotation.Nullable;

/**
 * The places in the main lobby a board can be shown. A board names its slot in the definitions the site worker writes;
 * each slot shows whichever of the selected game type and category's boards names it.
 */
public enum GameLeaderboardSlot {

    CENTER_BOARD(11.5, 94, 189.5),
    CENTER_BOARD_1(32.5, 94, 194.5),
    CENTER_BOARD_2(24.5, 94, 199.5),
    CENTER_BOARD_3(18.5, 94, 198.5),
    CENTER_BOARD_4(4.5, 94, 198.5),
    CENTER_BOARD_5(-2.5, 94, 199.5),
    CENTER_BOARD_6(-9.5, 94, 194.5),
    LEAD_1(-30.5, 82, 180),
    LEAD_2(-36.5, 82, 180),
    LEAD_3(-28, 82, 153),
    LEAD_4(-35, 82, 153),
    LEAD_5(-42, 82, 153),
    CIRCULAR_1_CENTER(-28, 89, 183),
    CIRCULAR_1_OUTER_1(-34.5, 89, 183),
    CIRCULAR_1_OUTER_2(-52.5, 89, 183),
    CIRCULAR_1_OUTER_3(-46, 89, 150),
    CIRCULAR_1_OUTER_4(-38.5, 89, 150),
    CIRCULAR_1_OUTER_5(-31, 89, 150),
    CIRCULAR_1_OUTER_6(-25, 89, 150),
    UPPER_CENTER_1(-25, 89, 172.5),
    UPPER_CENTER_2(-25, 89, 160.5),

    ;

    public static final GameLeaderboardSlot[] VALUES = values();
    public static final String WORLD = "MainLobby";

    private final double x;
    private final double y;
    private final double z;

    GameLeaderboardSlot(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Nullable
    public static GameLeaderboardSlot fromName(String name) {
        for (GameLeaderboardSlot slot : VALUES) {
            if (slot.name().equals(name)) {
                return slot;
            }
        }
        return null;
    }

    /**
     * Where the switchers stand.
     */
    public enum Switcher {
        GAME_TYPE(-44.5, 83, 172.5),
        CATEGORY(-47.5, 83, 166.5),
        TIME(-44.5, 83, 160.5),
        PAGE(-15.5, 83, 158);

        private final double x;
        private final double y;
        private final double z;

        Switcher(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Nullable
        public Location location() {
            return GameLeaderboardSlot.location(x, y, z);
        }
    }

    /**
     * Null if the lobby world isn't loaded.
     */
    @Nullable
    public Location location() {
        return location(x, y, z);
    }

    @Nullable
    private static Location location(double x, double y, double z) {
        World world = Bukkit.getWorld(WORLD);
        return world == null ? null : new Location(world, x, y, z);
    }
}
