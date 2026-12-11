package com.ebicep.warlords.leaderboards;

import com.ebicep.warlords.database.DatabaseManager;
import com.ebicep.warlords.leaderboards.GameLeaderboardModel.BoardResult;
import com.ebicep.warlords.leaderboards.GameLeaderboardModel.Meta;
import com.ebicep.warlords.leaderboards.GameLeaderboardModel.Rank;
import com.ebicep.warlords.permissions.Permissions;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Projections;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bson.Document;

import javax.annotation.Nullable;
import java.time.Instant;
import java.util.*;

/**
 * Reads what the site worker writes. Every method blocks: call them off the main thread.
 */
public final class GameLeaderboardRepository {

    public static final String SITE_DATABASE = "WarlordsSite";
    public static final String BOARDS_COLLECTION = "game_leaderboards";
    public static final String RANKS_COLLECTION = "game_leaderboard_ranks";
    public static final String META_COLLECTION = "game_leaderboard_meta";
    public static final String META_ID = "meta";
    private static final String PLAYERS_COLLECTION = "Players_Information";
    private static final int IN_BATCH_SIZE = 1000;

    private GameLeaderboardRepository() {
    }

    private static MongoDatabase siteDatabase() {
        return DatabaseManager.mongoClient.getDatabase(SITE_DATABASE);
    }

    /**
     * When the last worker sync finished, or null if the worker hasn't written any boards yet.
     */
    @Nullable
    public static Instant findUpdatedAt() {
        Document document = siteDatabase().getCollection(META_COLLECTION)
                                          .find(Filters.eq("_id", META_ID))
                                          .projection(Projections.include("updatedAt"))
                                          .first();
        if (document == null || document.getDate("updatedAt") == null) {
            return null;
        }
        return document.getDate("updatedAt").toInstant();
    }

    @Nullable
    public static Meta findMeta() {
        Document document = siteDatabase().getCollection(META_COLLECTION).find(Filters.eq("_id", META_ID)).first();
        return document == null ? null : Meta.fromDocument(document);
    }

    /**
     * Every board in every window, keyed {@link GameLeaderboards#resultKey}.
     */
    public static Map<String, BoardResult> findBoards() {
        Map<String, BoardResult> boards = new HashMap<>();
        for (Document document : siteDatabase().getCollection(BOARDS_COLLECTION).find()) {
            String windowKey = document.getString("windowKey");
            String board = document.getString("board");
            if (windowKey != null && board != null) {
                boards.put(GameLeaderboards.resultKey(windowKey, board), BoardResult.fromDocument(document));
            }
        }
        return boards;
    }

    /**
     * The given players' ranks in every window, keyed by player then {@link GameLeaderboards#resultKey}. Players who
     * aren't ranked anywhere are mapped to an empty map.
     */
    public static Map<UUID, Map<String, Rank>> findRanks(Collection<UUID> uuids) {
        Map<UUID, Map<String, Rank>> ranks = new HashMap<>();
        uuids.forEach(uuid -> ranks.put(uuid, new HashMap<>()));
        for (List<String> batch : batches(uuids.stream().map(UUID::toString).toList())) {
            for (Document document : siteDatabase().getCollection(RANKS_COLLECTION).find(Filters.in("uuid", batch))) {
                UUID uuid = parseUuid(document.get("uuid"));
                String windowKey = document.getString("windowKey");
                Document boardRanks = document.get("ranks", Document.class);
                if (uuid == null || windowKey == null || boardRanks == null) {
                    continue;
                }
                Map<String, Rank> playerRanks = ranks.computeIfAbsent(uuid, k -> new HashMap<>());
                boardRanks.forEach((board, rank) -> {
                    if (rank instanceof Document rankDocument) {
                        playerRanks.put(GameLeaderboards.resultKey(windowKey, board), Rank.fromDocument(rankDocument));
                    }
                });
            }
        }
        return ranks;
    }

    /**
     * Name colors from the players' permissions in the game database. Players not found are left out.
     */
    public static Map<UUID, NamedTextColor> findNameColors(Collection<UUID> uuids) {
        Map<UUID, NamedTextColor> colors = new HashMap<>();
        for (List<UUID> batch : batches(new ArrayList<>(uuids))) {
            for (Document document : DatabaseManager.warlordsDatabase.getCollection(PLAYERS_COLLECTION)
                                                                     .find(Filters.in("uuid", batch))
                                                                     .projection(Projections.include("uuid", "permissions"))
            ) {
                UUID uuid = parseUuid(document.get("uuid"));
                if (uuid != null) {
                    colors.put(uuid, Permissions.getColor(document.getList("permissions", String.class, List.of())));
                }
            }
        }
        return colors;
    }

    @Nullable
    static UUID parseUuid(Object value) {
        if (value instanceof UUID uuid) {
            return uuid;
        }
        if (value instanceof String string) {
            try {
                return UUID.fromString(string);
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
        return null;
    }

    private static <T> List<List<T>> batches(List<T> values) {
        List<List<T>> batches = new ArrayList<>();
        for (int i = 0; i < values.size(); i += IN_BATCH_SIZE) {
            batches.add(values.subList(i, Math.min(values.size(), i + IN_BATCH_SIZE)));
        }
        return batches;
    }
}
