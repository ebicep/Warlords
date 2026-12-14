package com.ebicep.warlords.database.repositories.player;

import com.ebicep.warlords.database.repositories.events.pojos.GameEvents;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.database.repositories.player.pojos.pve.DatabasePlayerPvE;
import com.ebicep.warlords.database.repositories.player.pojos.pve.events.DatabasePlayerPvEEventStats;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.convert.MappingMongoConverter;
import org.springframework.data.mongodb.core.convert.MongoCustomConversions;
import org.springframework.data.mongodb.core.convert.NoOpDbRefResolver;
import org.springframework.data.mongodb.core.convert.QueryMapper;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerQueriesTest {

    private static final long START = 1_700_000_000L;

    /**
     * Reads event stats put where the query looks, as a wrong path would find nobody to reward.
     */
    @Test
    void eventPlayersQueriesLookWhereTheEventsStatsAre() {
        // not an @EnumSource, which needs classes of plugins that aren't there in tests
        for (GameEvents event : GameEvents.VALUES) {
            assertQueryLooksWhereStatsAre(event);
        }
    }

    private static void assertQueryLooksWhereStatsAre(GameEvents event) {
        MongoCustomConversions conversions = new MongoCustomConversions(List.of());
        MongoMappingContext context = new MongoMappingContext();
        context.setSimpleTypeHolder(conversions.getSimpleTypeHolder());
        MappingMongoConverter converter = new MappingMongoConverter(NoOpDbRefResolver.INSTANCE, context);
        converter.setCustomConversions(conversions);
        converter.afterPropertiesSet();

        Document query = new QueryMapper(converter).getMappedObject(
                event.getPlayersQuery(START).getQueryObject(),
                context.getRequiredPersistentEntity(DatabasePlayer.class)
        );
        Map.Entry<String, Object> condition = query.entrySet().iterator().next();
        assertEquals(new Document("$exists", true), condition.getValue());

        // a whole player needs server classes to be created, so only the event stats are read
        String eventStatsPath = context.getRequiredPersistentEntity(DatabasePlayer.class).getRequiredPersistentProperty("pveStats").getFieldName() + "." +
                context.getRequiredPersistentEntity(DatabasePlayerPvE.class).getRequiredPersistentProperty("eventStats").getFieldName() + ".";
        assertTrue(condition.getKey().startsWith(eventStatsPath), condition.getKey());

        Document eventStats = new Document();
        Document parent = eventStats;
        for (String part : condition.getKey().substring(eventStatsPath.length()).split("\\.")) {
            Document child = new Document();
            parent.append(part, child);
            parent = child;
        }
        assertNotNull(event.eventsStatsFunction.apply(converter.read(DatabasePlayerPvEEventStats.class, eventStats)).get(START), event.name);
    }

}
