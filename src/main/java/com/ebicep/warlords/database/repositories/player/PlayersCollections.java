package com.ebicep.warlords.database.repositories.player;

import com.ebicep.warlords.util.java.DateUtil;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

public enum PlayersCollections {

    LIFETIME("Lifetime", "Players_Information") {
        @Override
        public boolean shouldUpdate(Instant dateOfGame) {
            return true;
        }
    },
    MONTHLY("Monthly", "Players_Information_Monthly") {
        @Override
        public boolean shouldUpdate(Instant dateOfGame) {
            return DateUtil.getResetDateCurrentMonth()
                           .isBefore(dateOfGame);
        }
    },
    SEASON_12("Season 12", "Players_Information_Season_12") {
        @Override
        public boolean shouldUpdate(Instant dateOfGame) {
            return ACTIVE_COLLECTIONS.contains(this);
        }
    },
//    SEASON_11("Season 11", "Players_Information_Season_11") {
//        @Override
//        public boolean shouldUpdate(Instant dateOfGame) {
//            return ACTIVE_COLLECTIONS.contains(this);
//        }
//    },
//    SEASON_10("Season 10", "Players_Information_Season_10") {
//        @Override
//        public boolean shouldUpdate(Instant dateOfGame) {
//            return ACTIVE_COLLECTIONS.contains(this);
//        }
//    },
//    SEASON_9("Season 9", "Players_Information_Season_9") {
//        @Override
//        public boolean shouldUpdate(Instant dateOfGame) {
//            return ACTIVE_COLLECTIONS.contains(this);
//        }
//    },
//    SEASON_8("Season 8", "Players_Information_Season_8") {
//        @Override
//        public boolean shouldUpdate(Instant dateOfGame) {
//            return ACTIVE_COLLECTIONS.contains(this);
//        }
//    },
//    SEASON_7("Season 7", "Players_Information_Season_7") {
//        @Override
//        public boolean shouldUpdate(Instant dateOfGame) {
//            return ACTIVE_COLLECTIONS.contains(this);
//        }
//    },
//        SEASON_6("Season 6", "Players_Information_Season_6") {
//        @Override
//        public boolean shouldUpdate(Instant dateOfGame) {
//            return ACTIVE_COLLECTIONS.contains(this);
//        }
//    },
//    SEASON_5("Season 5", "Players_Information_Season_5") {
//        @Override
//        public boolean shouldUpdate(Instant dateOfGame) {
//            return ACTIVE_COLLECTIONS.contains(this);
//        }
//    },
//    SEASON_4("Season 4", "Players_Information_Season_4") {
//        @Override
//        public boolean shouldUpdate(Instant dateOfGame) {
//            return ACTIVE_COLLECTIONS.contains(this);
//        }
//    },

    WEEKLY("Weekly", "Players_Information_Weekly") {
        @Override
        public boolean shouldUpdate(Instant dateOfGame) {
            return DateUtil.getResetDateCurrentWeek()
                           .isBefore(dateOfGame);
        }
    },
    DAILY("Daily", "Players_Information_Daily") {
        @Override
        public boolean shouldUpdate(Instant dateOfGame) {
            return DateUtil.getResetDateToday()
                           .isBefore(dateOfGame);
        }
    },
//    TEMP("TEMP1", "TEMP1", "TEMP1") {
//        @Override
//        public boolean shouldUpdate(Instant dateOfGame) {
//            return false;
//        }
//    },
//    TEMP2("TEMP2", "TEMP2", "TEMP2") {
//        @Override
//        public boolean shouldUpdate(Instant dateOfGame) {
//            return false;
//        }
//    },

    ;

    public static final PlayersCollections[] VALUES = values();
    public static final List<PlayersCollections> ACTIVE_COLLECTIONS = Arrays.asList(LIFETIME, MONTHLY, SEASON_12, WEEKLY, DAILY);

    public final String name;
    public final String collectionName;

    PlayersCollections(String name, String collectionName) {
        this.name = name;
        this.collectionName = collectionName;
    }

    public abstract boolean shouldUpdate(Instant dateOfGame);

}
