package com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent.glacialdefiance.classes;

import com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent.glacialdefiance.PvEEventChristmasAdventGlacialDefianceStatsWarlordsSpecs;

public class DatabaseMagePvEEventChristmasAdventGlacialDefiance implements PvEEventChristmasAdventGlacialDefianceStatsWarlordsSpecs {

    protected DatabaseBasePvEEventChristmasAdventGlacialDefiance pyromancer = new DatabaseBasePvEEventChristmasAdventGlacialDefiance();
    protected DatabaseBasePvEEventChristmasAdventGlacialDefiance cryomancer = new DatabaseBasePvEEventChristmasAdventGlacialDefiance();
    protected DatabaseBasePvEEventChristmasAdventGlacialDefiance aquamancer = new DatabaseBasePvEEventChristmasAdventGlacialDefiance();

    public DatabaseMagePvEEventChristmasAdventGlacialDefiance() {
        super();
    }

    @Override
    public DatabaseBasePvEEventChristmasAdventGlacialDefiance[] getSpecs() {
        return new DatabaseBasePvEEventChristmasAdventGlacialDefiance[]{pyromancer, cryomancer, aquamancer};
    }

    public DatabaseBasePvEEventChristmasAdventGlacialDefiance getPyromancer() {
        return pyromancer;
    }

    public DatabaseBasePvEEventChristmasAdventGlacialDefiance getCryomancer() {
        return cryomancer;
    }

    public DatabaseBasePvEEventChristmasAdventGlacialDefiance getAquamancer() {
        return aquamancer;
    }

}
