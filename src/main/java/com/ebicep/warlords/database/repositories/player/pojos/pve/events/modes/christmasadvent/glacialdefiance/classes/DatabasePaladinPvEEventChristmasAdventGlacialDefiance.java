package com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent.glacialdefiance.classes;

import com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent.glacialdefiance.PvEEventChristmasAdventGlacialDefianceStatsWarlordsSpecs;

public class DatabasePaladinPvEEventChristmasAdventGlacialDefiance implements PvEEventChristmasAdventGlacialDefianceStatsWarlordsSpecs {

    private DatabaseBasePvEEventChristmasAdventGlacialDefiance avenger = new DatabaseBasePvEEventChristmasAdventGlacialDefiance();
    private DatabaseBasePvEEventChristmasAdventGlacialDefiance crusader = new DatabaseBasePvEEventChristmasAdventGlacialDefiance();
    private DatabaseBasePvEEventChristmasAdventGlacialDefiance protector = new DatabaseBasePvEEventChristmasAdventGlacialDefiance();

    public DatabasePaladinPvEEventChristmasAdventGlacialDefiance() {
        super();
    }

    @Override
    public DatabaseBasePvEEventChristmasAdventGlacialDefiance[] getSpecs() {
        return new DatabaseBasePvEEventChristmasAdventGlacialDefiance[]{avenger, crusader, protector};
    }

    public DatabaseBasePvEEventChristmasAdventGlacialDefiance getAvenger() {
        return avenger;
    }

    public DatabaseBasePvEEventChristmasAdventGlacialDefiance getCrusader() {
        return crusader;
    }

    public DatabaseBasePvEEventChristmasAdventGlacialDefiance getProtector() {
        return protector;
    }

}
