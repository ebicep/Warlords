package com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent.glacialdefiance.classes;

import com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent.glacialdefiance.PvEEventChristmasAdventGlacialDefianceStatsWarlordsSpecs;

public class DatabaseShamanPvEEventChristmasAdventGlacialDefiance implements PvEEventChristmasAdventGlacialDefianceStatsWarlordsSpecs {

    private DatabaseBasePvEEventChristmasAdventGlacialDefiance thunderlord = new DatabaseBasePvEEventChristmasAdventGlacialDefiance();
    private DatabaseBasePvEEventChristmasAdventGlacialDefiance spiritguard = new DatabaseBasePvEEventChristmasAdventGlacialDefiance();
    private DatabaseBasePvEEventChristmasAdventGlacialDefiance earthwarden = new DatabaseBasePvEEventChristmasAdventGlacialDefiance();

    public DatabaseShamanPvEEventChristmasAdventGlacialDefiance() {
        super();
    }

    @Override
    public DatabaseBasePvEEventChristmasAdventGlacialDefiance[] getSpecs() {
        return new DatabaseBasePvEEventChristmasAdventGlacialDefiance[]{thunderlord, spiritguard, earthwarden};
    }

    public DatabaseBasePvEEventChristmasAdventGlacialDefiance getThunderlord() {
        return thunderlord;
    }

    public DatabaseBasePvEEventChristmasAdventGlacialDefiance getSpiritguard() {
        return spiritguard;
    }

    public DatabaseBasePvEEventChristmasAdventGlacialDefiance getEarthwarden() {
        return earthwarden;
    }

}
