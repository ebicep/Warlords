package com.ebicep.warlords.database.repositories.games.pojos;

import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which of the {@link DatabaseGameBase#previousGames last games} a player is looking at in the lobby, and whose ability stats in each game.
 */
public class GameHologramSelection {

    private static final Map<UUID, GameHologramSelection> SELECTIONS = new ConcurrentHashMap<>();

    public static GameHologramSelection get(Player player) {
        return SELECTIONS.computeIfAbsent(player.getUniqueId(), uuid -> new GameHologramSelection());
    }

    public static void remove(UUID uuid) {
        SELECTIONS.remove(uuid);
    }

    /**
     * Moves everyone to the latest game.
     */
    public static void resetAll() {
        SELECTIONS.values().forEach(selection -> selection.game = DatabaseGameBase.previousGames.size() - 1);
    }

    private final Map<DatabaseGameBase, Integer> abilityStatsPlayers = new HashMap<>();
    private int game = Math.max(0, DatabaseGameBase.previousGames.size() - 1);

    private GameHologramSelection() {
    }

    /**
     * @return index in {@link DatabaseGameBase#previousGames}
     */
    public int getGame() {
        return game;
    }

    public void setGame(int game) {
        this.game = game;
    }

    /**
     * @return index of the player whose ability stats are shown for the game
     */
    public int getAbilityStatsPlayer(DatabaseGameBase databaseGame) {
        return abilityStatsPlayers.getOrDefault(databaseGame, 0);
    }

    /**
     * Sets whose ability stats are shown for the selected game.
     */
    public void setAbilityStatsPlayer(int index) {
        abilityStatsPlayers.put(DatabaseGameBase.previousGames.get(game), index);
    }

}
