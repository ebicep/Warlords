package com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent.glacialdefiance.classes;

import com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent.glacialdefiance.PvEEventChristmasAdventGlacialDefianceStatsWarlordsSpecs;

public class DatabaseRoguePvEEventChristmasAdventGlacialDefiance implements PvEEventChristmasAdventGlacialDefianceStatsWarlordsSpecs {

    private DatabaseBasePvEEventChristmasAdventGlacialDefiance assassin = new DatabaseBasePvEEventChristmasAdventGlacialDefiance();
    private DatabaseBasePvEEventChristmasAdventGlacialDefiance vindicator = new DatabaseBasePvEEventChristmasAdventGlacialDefiance();
    private DatabaseBasePvEEventChristmasAdventGlacialDefiance apothecary = new DatabaseBasePvEEventChristmasAdventGlacialDefiance();

    public DatabaseRoguePvEEventChristmasAdventGlacialDefiance() {
        super();
    }

    @Override
    public DatabaseBasePvEEventChristmasAdventGlacialDefiance[] getSpecs() {
        return new DatabaseBasePvEEventChristmasAdventGlacialDefiance[]{assassin, vindicator, apothecary};
    }


    public DatabaseBasePvEEventChristmasAdventGlacialDefiance getAssassin() {
        return assassin;
    }

    public DatabaseBasePvEEventChristmasAdventGlacialDefiance getVindicator() {
        return vindicator;
    }

    public DatabaseBasePvEEventChristmasAdventGlacialDefiance getApothecary() {
        return apothecary;
    }
}
