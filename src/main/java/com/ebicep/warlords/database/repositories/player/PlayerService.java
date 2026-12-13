package com.ebicep.warlords.database.repositories.player;

import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import org.bson.Document;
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

@Service
public interface PlayerService {

    DatabasePlayer create(DatabasePlayer player, PlayersCollections collection);

    DatabasePlayer update(DatabasePlayer player);

    DatabasePlayer update(DatabasePlayer player, PlayersCollections collection);

    void updateMany(Query query, UpdateDefinition update, Class<?> clazz, PlayersCollections collection);

    void delete(DatabasePlayer player);

    void delete(DatabasePlayer player, PlayersCollections collection);

    void deleteAll();

    void deleteAll(PlayersCollections collection);

    //DatabasePlayer findOne(Criteria criteria, PlayersCollections collection);

    Optional<DatabasePlayer> findByUUID(UUID uuid);

    Optional<DatabasePlayer> findByUUID(UUID uuid, PlayersCollections collection);

    Optional<DatabasePlayer> findByUUID(UUID uuid, PlayersCollections collection, boolean allowDbLoad);

    Optional<DatabasePlayer> reloadFromDatabase(UUID uuid, PlayersCollections collection);

    DatabasePlayer findByNameIgnoreCase(String name);

    List<DatabasePlayer> findAll();

    List<DatabasePlayer> findAll(PlayersCollections collections);

    List<DatabasePlayer> find(Query query, PlayersCollections collection);

    /**
     * Runs the action for each player found without holding all of them in memory. Doesn't use or add to the cache.
     */
    void forEach(Query query, PlayersCollections collection, Consumer<DatabasePlayer> action);

    BulkOperations bulkOps();

    List<DatabasePlayer> getPlayersSorted(Aggregation aggregation, PlayersCollections collections);

    <T> T convertDocumentToClass(Document document, Class<T> clazz);

    void renameCollection(String collectionName, String newCollectionName, boolean dropTarget);

    void ensureIndexes();

    /**
     * Creates the collection if it doesn't exist, then its indexes.
     */
    void ensureIndexes(PlayersCollections collection);

    /**
     * Whether the collection holds a player document created before the instant. False if it's empty or doesn't exist.
     */
    boolean hasPlayersCreatedBefore(Instant instant, PlayersCollections collection);

}
