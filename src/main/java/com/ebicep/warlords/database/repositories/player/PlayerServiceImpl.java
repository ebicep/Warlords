package com.ebicep.warlords.database.repositories.player;


import com.ebicep.warlords.database.DatabaseHealth;
import com.ebicep.warlords.database.DatabaseManager;
import com.ebicep.warlords.database.PlayerCache;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.util.chat.ChatUtils;
import org.bson.Document;
import org.bukkit.Bukkit;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.UpdateDefinition;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

@Service("playerService")
public class PlayerServiceImpl implements PlayerService {

    final
    PlayerRepository playerRepository;

    public PlayerServiceImpl(PlayerRepository playerRepository) {
        this.playerRepository = playerRepository;
    }

    @Override
    public DatabasePlayer create(DatabasePlayer player, PlayersCollections collection) {
        DatabasePlayer p = playerRepository.create(player, collection);
        ChatUtils.MessageType.PLAYER_SERVICE.sendMessage("Created: - " + p + " in " + collection);
        return p;
    }

    @Override
    public DatabasePlayer update(DatabasePlayer player) {
        DatabasePlayer p = playerRepository.save(player);
        ChatUtils.MessageType.PLAYER_SERVICE.sendMessage("Updated: - " + p);
        return p;
    }

    @Override
    public DatabasePlayer update(DatabasePlayer player, PlayersCollections collection) {
        ChatUtils.MessageType.PLAYER_SERVICE.sendMessage("Updating: - " + player + " in " + collection);
        DatabasePlayer p = playerRepository.save(player, collection);
        ChatUtils.MessageType.PLAYER_SERVICE.sendMessage("Updated: - " + p + " in " + collection);
        return p;
    }

    @Override
    public void updateMany(Query query, UpdateDefinition update, Class<?> clazz, PlayersCollections collection) {
        playerRepository.updateMany(query, update, clazz, collection);
        ChatUtils.MessageType.PLAYER_SERVICE.sendMessage("UpdatedMany (" + query + ") - (" + update + ") in " + collection.collectionName);
    }

    @Override
    public void delete(DatabasePlayer player) {
        playerRepository.delete(player);
        ChatUtils.MessageType.PLAYER_SERVICE.sendMessage("Deleted: - " + player);
    }

    @Override
    public void delete(DatabasePlayer player, PlayersCollections collection) {
        playerRepository.delete(player, collection);
        ChatUtils.MessageType.PLAYER_SERVICE.sendMessage("Deleted: - " + player + " in " + collection);
    }

    @Override
    public void deleteAll() {
        playerRepository.deleteAll();
    }

    @Override
    public void deleteAll(PlayersCollections collection) {
        playerRepository.deleteAll(collection);
    }

    @Override
    public Optional<DatabasePlayer> findByUUID(UUID uuid) {
        return findByUUID(uuid, PlayersCollections.LIFETIME);
    }

    @Override
    public Optional<DatabasePlayer> findByUUID(UUID uuid, PlayersCollections collection) {
        return findByUUID(uuid, collection, !Bukkit.isPrimaryThread());
    }

    @Override
    public Optional<DatabasePlayer> findByUUID(UUID uuid, PlayersCollections collection, boolean allowDbLoad) {
        DatabasePlayer cached = DatabaseManager.PLAYER_CACHE.get(uuid, collection);
        if (cached != null && cached.getId() != null) {
            return Optional.of(cached);
        }
        if (cached != null && !allowDbLoad) {
            return Optional.of(cached);
        }
        if (!allowDbLoad || !DatabaseHealth.isOperational()) {
            return cached != null ? Optional.of(cached) : Optional.empty();
        }
        return loadFromDatabase(uuid, collection, cached);
    }

    @Override
    public Optional<DatabasePlayer> reloadFromDatabase(UUID uuid, PlayersCollections collection) {
        return playerRepository.findByUUID(uuid, collection);
    }

    private Optional<DatabasePlayer> loadFromDatabase(UUID uuid, PlayersCollections collection, DatabasePlayer cachedStub) {
        try (PlayerCache.Load ignored = DatabaseManager.PLAYER_CACHE.beginLoad()) {
            DatabasePlayer player = playerRepository.findByUUID(uuid, collection).orElse(null);
            if (player != null) {
                return Optional.of(DatabaseManager.cachePlayer(collection, player));
            }
            return cachedStub != null ? Optional.of(cachedStub) : Optional.empty();
        } catch (RuntimeException e) {
            if (DatabaseHealth.isMongoFailure(e)) {
                DatabaseHealth.markUnhealthy(e);
                return cachedStub != null ? Optional.of(cachedStub) : Optional.empty();
            }
            throw e;
        }
    }

    @Override
    public DatabasePlayer findByNameIgnoreCase(String name) {
        return playerRepository.findByNameIgnoreCase(name);
    }

    @Override
    public List<DatabasePlayer> findAll() {
        return playerRepository.findAll();
    }

    @Override
    public List<DatabasePlayer> findAll(PlayersCollections collections) {
        return playerRepository.findAll(collections);
    }

    @Override
    public List<DatabasePlayer> find(Query query, PlayersCollections collection) {
        return playerRepository.find(query, collection);
    }

    @Override
    public void forEach(Query query, PlayersCollections collection, Consumer<DatabasePlayer> action) {
        playerRepository.forEach(query, collection, action);
    }

    @Override
    public BulkOperations bulkOps() {
        return playerRepository.bulkOps(); //WARNING DO NOT USE IN SCENARIO WITH PLAYERS ONLINE
    }


    @Override
    public List<DatabasePlayer> getPlayersSorted(Aggregation aggregation, PlayersCollections collections) {
        return playerRepository.getPlayersSorted(aggregation, collections);
    }

    @Override
    public <T> T convertDocumentToClass(Document document, Class<T> clazz) {
        return playerRepository.convertDocumentToClass(document, clazz);
    }

    @Override
    public void renameCollection(String collectionName, String newCollectionName, boolean dropTarget) {
        playerRepository.renameCollection(collectionName, newCollectionName, dropTarget);
    }

    @Override
    public void ensureIndexes() {
        playerRepository.ensureIndexes();
    }

    @Override
    public void ensureIndexes(PlayersCollections collection) {
        playerRepository.ensureIndexes(collection);
    }

    @Override
    public boolean hasPlayersCreatedBefore(Instant instant, PlayersCollections collection) {
        return playerRepository.hasPlayersCreatedBefore(instant, collection);
    }

}
