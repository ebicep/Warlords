package com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent.glacialdefiance.classes;


import com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent.glacialdefiance.PvEEventChristmasAdventGlacialDefianceStatsWarlordsSpecs;

public class DatabaseArcanistPvEEventChristmasAdventGlacialDefiance implements PvEEventChristmasAdventGlacialDefianceStatsWarlordsSpecs {

    private DatabaseBasePvEEventChristmasAdventGlacialDefiance conjurer = new DatabaseBasePvEEventChristmasAdventGlacialDefiance();
    private DatabaseBasePvEEventChristmasAdventGlacialDefiance sentinel = new DatabaseBasePvEEventChristmasAdventGlacialDefiance();
    private DatabaseBasePvEEventChristmasAdventGlacialDefiance luminary = new DatabaseBasePvEEventChristmasAdventGlacialDefiance();

    public DatabaseArcanistPvEEventChristmasAdventGlacialDefiance() {
        super();
    }

    @Override
    public DatabaseBasePvEEventChristmasAdventGlacialDefiance[] getSpecs() {
        return new DatabaseBasePvEEventChristmasAdventGlacialDefiance[]{conjurer, sentinel, luminary};
    }


    public DatabaseBasePvEEventChristmasAdventGlacialDefiance getConjurer() {
        return conjurer;
    }

    public DatabaseBasePvEEventChristmasAdventGlacialDefiance getSentinel() {
        return sentinel;
    }

    public DatabaseBasePvEEventChristmasAdventGlacialDefiance getLuminary() {
        return luminary;
    }

}
