package com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent.glacialdefiance.classes;


import com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent.glacialdefiance.PvEEventChristmasAdventGlacialDefianceStatsWarlordsSpecs;

public class DatabaseWarriorPvEEventChristmasAdventGlacialDefiance implements PvEEventChristmasAdventGlacialDefianceStatsWarlordsSpecs {

    private DatabaseBasePvEEventChristmasAdventGlacialDefiance berserker = new DatabaseBasePvEEventChristmasAdventGlacialDefiance();
    private DatabaseBasePvEEventChristmasAdventGlacialDefiance defender = new DatabaseBasePvEEventChristmasAdventGlacialDefiance();
    private DatabaseBasePvEEventChristmasAdventGlacialDefiance revenant = new DatabaseBasePvEEventChristmasAdventGlacialDefiance();

    public DatabaseWarriorPvEEventChristmasAdventGlacialDefiance() {
        super();
    }

    @Override
    public DatabaseBasePvEEventChristmasAdventGlacialDefiance[] getSpecs() {
        return new DatabaseBasePvEEventChristmasAdventGlacialDefiance[]{berserker, defender, revenant};
    }


    public DatabaseBasePvEEventChristmasAdventGlacialDefiance getBerserker() {
        return berserker;
    }

    public DatabaseBasePvEEventChristmasAdventGlacialDefiance getDefender() {
        return defender;
    }

    public DatabaseBasePvEEventChristmasAdventGlacialDefiance getRevenant() {
        return revenant;
    }

}
