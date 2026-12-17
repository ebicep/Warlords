package com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent.glacialdefiance;


import com.ebicep.warlords.database.repositories.games.pojos.DatabaseGamePlayerResult;
import com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.glacialdefiance.DatabaseGamePlayerPvEEventGlacialDefiance;
import com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.glacialdefiance.DatabaseGamePvEEventGlacialDefiance;
import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.database.repositories.player.pojos.pve.events.modes.christmasadvent.glacialdefiance.classes.*;
import com.ebicep.warlords.game.GameMode;
import com.ebicep.warlords.player.general.Classes;

public class DatabasePlayerPvEEventChristmasAdventGlacialDefiancePlayerCountStats implements PvEEventChristmasAdventGlacialDefianceStatsWarlordsClasses {

    private DatabaseMagePvEEventChristmasAdventGlacialDefiance mage = new DatabaseMagePvEEventChristmasAdventGlacialDefiance();
    private DatabaseWarriorPvEEventChristmasAdventGlacialDefiance warrior = new DatabaseWarriorPvEEventChristmasAdventGlacialDefiance();
    private DatabasePaladinPvEEventChristmasAdventGlacialDefiance paladin = new DatabasePaladinPvEEventChristmasAdventGlacialDefiance();
    private DatabaseShamanPvEEventChristmasAdventGlacialDefiance shaman = new DatabaseShamanPvEEventChristmasAdventGlacialDefiance();
    private DatabaseRoguePvEEventChristmasAdventGlacialDefiance rogue = new DatabaseRoguePvEEventChristmasAdventGlacialDefiance();
    private DatabaseArcanistPvEEventChristmasAdventGlacialDefiance arcanist = new DatabaseArcanistPvEEventChristmasAdventGlacialDefiance();

    @Override
    public PvEEventChristmasAdventGlacialDefianceStatsWarlordsSpecs getClass(Classes classes) {
        return switch (classes) {
            case MAGE -> mage;
            case WARRIOR -> warrior;
            case PALADIN -> paladin;
            case SHAMAN -> shaman;
            case ROGUE -> rogue;
            case ARCANIST -> arcanist;
        };
    }

    @Override
    public void updateStats(
            DatabasePlayer databasePlayer,
            DatabaseGamePvEEventGlacialDefiance databaseGame,
            GameMode gameMode,
            DatabaseGamePlayerPvEEventGlacialDefiance gamePlayer,
            DatabaseGamePlayerResult result,
            int multiplier,
            PlayersCollections playersCollection
    ) {
        updateSpecStats(databasePlayer, databaseGame, gameMode, gamePlayer, result, multiplier, playersCollection);
    }
}
