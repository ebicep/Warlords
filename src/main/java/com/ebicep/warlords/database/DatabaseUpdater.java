package com.ebicep.warlords.database;

import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.database.repositories.games.GameService;
import com.ebicep.warlords.database.repositories.games.GamesCollections;
import com.ebicep.warlords.database.repositories.games.pojos.DatabaseGameBase;
import com.ebicep.warlords.database.repositories.player.PlayerService;
import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.util.chat.ChatUtils;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DatabaseUpdater {

    private static final ExecutorService VIRTUAL_THREAD_EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();
    private static final Duration SHUTDOWN_SAVE_LIMIT = Duration.ofSeconds(30);
    static final PlayerSaveTracker PLAYER_SAVES = new PlayerSaveTracker();

    private record PendingGameSave(DatabaseGameBase game, GamesCollections collection) {
    }

    private static final Set<PendingGameSave> PENDING_GAME_SAVES = ConcurrentHashMap.newKeySet();

    public static void clearQueue(PlayersCollections playersCollections) {
        PLAYER_SAVES.clearQueue(playersCollections);
    }

    public static void markPlayerForUpdate(DatabasePlayer databasePlayer, PlayersCollections playersCollections) {
        PLAYER_SAVES.queue(databasePlayer, playersCollections);
    }

    public static int getPendingUpdateCount() {
        return PLAYER_SAVES.pendingCount();
    }

    /**
     * Saves everyone queued and waits for it, including saves that were already running.
     */
    public static void updatePlayersBlocking(PlayerService playerService) {
        long deadline = System.nanoTime() + SHUTDOWN_SAVE_LIMIT.toNanos();
        // a player whose last save is still running is skipped, so this can take more than one go
        while (!PLAYER_SAVES.isEmpty() && (DatabaseHealth.isOperational() || PLAYER_SAVES.isSaving()) && System.nanoTime() < deadline) {
            updatePlayers(playerService);
            try {
                Thread.sleep(20);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        int pending = getPendingUpdateCount();
        if (pending > 0) {
            ChatUtils.MessageType.WARLORDS.sendErrorMessage(pending + " player updates remain unsaved after shutdown flush");
        }
    }

    public static void updatePlayers(PlayerService playerService) {
        if (!DatabaseHealth.isOperational() || playerService == null) {
            return;
        }
        for (PlayerSaveTracker.Save save : PLAYER_SAVES.startSaves()) {
            VIRTUAL_THREAD_EXECUTOR.execute(() -> {
                boolean saved = false;
                try {
                    saved = savePlayer(playerService, save);
                } finally {
                    PLAYER_SAVES.finish(save, saved);
                }
            });
        }
    }

    /**
     * @return false if it has to be tried again
     */
    private static boolean savePlayer(PlayerService playerService, PlayerSaveTracker.Save save) {
        PlayersCollections collection = save.collection();
        DatabasePlayer toSave = Optional
                .ofNullable(DatabaseManager.CACHED_PLAYERS.get(collection).get(save.player().getUuid()))
                .orElse(save.player());
        try {
            playerService.update(toSave, collection);
            return true;
        } catch (Exception e) {
            if (DatabaseHealth.isDuplicateKeyFailure(e) && toSave.getId() == null) {
                playerService.reloadFromDatabase(toSave.getUuid(), collection)
                             .ifPresent(reloaded -> markPlayerForUpdate(DatabaseManager.cachePlayer(collection, reloaded), collection));
                return true;
            }
            ChatUtils.MessageType.WARLORDS.sendErrorMessage("Error updating player " + toSave.getName() + " in collection " + collection);
            ChatUtils.MessageType.WARLORDS.sendErrorMessage(e);
            DatabaseHealth.markUnhealthy(e);
            return false;
        }
    }

    public static void updateGameAsync(DatabaseGameBase databaseGame) {
        if (!DatabaseManager.enabled) {
            return;
        }
        markGameForSave(databaseGame, GamesCollections.ALL);
        markGameForSave(databaseGame, databaseGame.getGameMode().getGamesCollections());
        flushPendingGameSaves();
    }

    public static void markGameForSave(DatabaseGameBase databaseGame, GamesCollections collection) {
        PENDING_GAME_SAVES.add(new PendingGameSave(databaseGame, collection));
    }

    public static int getPendingGameSaveCount() {
        return PENDING_GAME_SAVES.size();
    }

    public static void flushPendingGameSaves() {
        if (!DatabaseHealth.isOperational() || DatabaseManager.gameService == null || PENDING_GAME_SAVES.isEmpty()) {
            return;
        }
        List<PendingGameSave> pendingSaves = new ArrayList<>(PENDING_GAME_SAVES);
        PENDING_GAME_SAVES.clear();
        Warlords.newChain().async(() -> flushPendingGameSavesSync(DatabaseManager.gameService, pendingSaves)).execute();
    }

    public static void flushPendingGameSavesBlocking() {
        if (!DatabaseHealth.isOperational() || DatabaseManager.gameService == null || PENDING_GAME_SAVES.isEmpty()) {
            return;
        }
        List<PendingGameSave> pendingSaves = new ArrayList<>(PENDING_GAME_SAVES);
        PENDING_GAME_SAVES.clear();
        flushPendingGameSavesSync(DatabaseManager.gameService, pendingSaves);
    }

    private static void flushPendingGameSavesSync(GameService gameService, List<PendingGameSave> pendingSaves) {
        for (PendingGameSave pendingSave : pendingSaves) {
            try {
                gameService.save(pendingSave.game(), pendingSave.collection());
            } catch (Exception e) {
                PENDING_GAME_SAVES.add(pendingSave);
                ChatUtils.MessageType.WARLORDS.sendErrorMessage("Error saving game to collection " + pendingSave.collection());
                ChatUtils.MessageType.WARLORDS.sendErrorMessage(e);
                DatabaseHealth.markUnhealthy(e);
                break;
            }
        }
    }

}
