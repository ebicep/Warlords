package com.ebicep.warlords.database.repositories.player;


import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import org.bson.Document;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.UpdateDefinition;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

@Repository
public interface CustomPlayerRepository {

    DatabasePlayer create(DatabasePlayer player, PlayersCollections collection);

    DatabasePlayer save(DatabasePlayer player, PlayersCollections collection);

    void updateMany(Query query, UpdateDefinition update, Class<?> clazz, PlayersCollections collection);

    void delete(DatabasePlayer player, PlayersCollections collection);

    void deleteAll(PlayersCollections collection);

    DatabasePlayer findOne(Query query, PlayersCollections collection);

    Optional<DatabasePlayer> findByUUID(UUID uuid, PlayersCollections collection);

    List<DatabasePlayer> findAll(PlayersCollections collection);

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

    void ensureIndexes(PlayersCollections collection);

    boolean hasPlayersCreatedBefore(Instant instant, PlayersCollections collection);

}
