package com.ebicep.warlords.leaderboards;

import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.database.DatabaseManager;
import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.ctf.CTFStats;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.database.repositories.player.pojos.general.FutureMessage;
import com.ebicep.warlords.util.chat.ChatUtils;
import com.ebicep.warlords.util.java.DateUtil;
import com.mongodb.ErrorCategory;
import com.mongodb.MongoWriteException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bson.Document;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import javax.annotation.Nullable;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.function.ToLongFunction;

/**
 * The weekly experience bonus: the top three competitive CTF values of the week in each {@link Category} win universal
 * experience when the weekly stats reset. The winners are saved first, as one document per week, and each player is paid
 * from it, so a restart in between finishes the payout instead of skipping or repeating it.
 */
public final class WeeklyExperienceAwards {

    static final String COLLECTION = "Weekly_Leaderboards";
    /**
     * Players need more plays than this in the week to win anything.
     */
    static final int MIN_PLAYS = 3;
    private static final String SEPARATOR = "---------------------------------------------------";

    private WeeklyExperienceAwards() {
    }

    public enum Category {
        WINS("wins", "Wins", CTFStats::getWins, 1000, 750, 500),
        LOSSES("losses", "Losses", CTFStats::getLosses, 200, 150, 100),
        KILLS("kills", "Kills", CTFStats::getKills, 850, 600, 350),
        ASSISTS("assists", "Assists", CTFStats::getAssists, 850, 600, 350),
        DEATHS("deaths", "Deaths", CTFStats::getDeaths, 200, 150, 100),
        DHP("dhp", "DHP", CTFStats::getDHP, 1000, 750, 500),
        DHP_PER_GAME("dhp_per_game", "DHP Per Game", CTFStats::getDHPPerGame, 1000, 750, 500),
        DAMAGE("damage", "Damage", CTFStats::getDamage, 850, 600, 350),
        HEALING("healing", "Healing", CTFStats::getHealing, 850, 600, 350),
        ABSORBED("absorbed", "Absorbed", CTFStats::getAbsorbed, 850, 600, 350),
        FLAGS_CAPTURED("flags_captured", "Flags Captured", CTFStats::getFlagsCaptured, 600, 400, 200),
        FLAGS_RETURNED("flags_returned", "Flags Returned", CTFStats::getFlagsReturned, 600, 400, 200),
        ;

        public static final Category[] VALUES = values();

        final String key;
        final String displayName;
        final ToLongFunction<CTFStats> stat;
        /**
         * Experience for 1st, 2nd and 3rd place.
         */
        final int[] experience;

        Category(String key, String displayName, ToLongFunction<CTFStats> stat, int... experience) {
            this.key = key;
            this.displayName = displayName;
            this.stat = stat;
            this.experience = experience;
        }

        @Nullable
        static Category fromKey(String key) {
            for (Category category : VALUES) {
                if (category.key.equals(key)) {
                    return category;
                }
            }
            return null;
        }
    }

    /**
     * What ranking needs of a player: their plays and their value in every category.
     */
    record Row(UUID uuid, String name, int plays, Map<Category, Long> values) {
    }

    /**
     * A place in a category. Players tied on a value share the place and each get its full experience.
     */
    record Placement(Category category, int place, int experience) {
    }

    record Winner(UUID uuid, String name, List<Placement> placements) {

        long total() {
            return placements.stream().mapToLong(Placement::experience).sum();
        }
    }

    /**
     * The winners of each category: the top three distinct values among players with more than {@link #MIN_PLAYS} plays.
     * Zero values win nothing.
     */
    static List<Winner> rank(Collection<Row> rows) {
        Map<UUID, Winner> winners = new LinkedHashMap<>();
        for (Category category : Category.VALUES) {
            List<Row> eligible = rows.stream()
                                     .filter(row -> row.plays() > MIN_PLAYS && row.values().getOrDefault(category, 0L) > 0)
                                     .toList();
            List<Long> places = eligible.stream()
                                        .map(row -> row.values().get(category))
                                        .distinct()
                                        .sorted(Comparator.reverseOrder())
                                        .limit(category.experience.length)
                                        .toList();
            for (Row row : eligible) {
                int index = places.indexOf(row.values().get(category));
                if (index != -1) {
                    winners.computeIfAbsent(row.uuid(), uuid -> new Winner(uuid, row.name(), new ArrayList<>()))
                           .placements()
                           .add(new Placement(category, index + 1, category.experience[index]));
                }
            }
        }
        return new ArrayList<>(winners.values());
    }

    /**
     * The id of this week's award, which is also the id of its document: the date of the week's Monday. Not taken from
     * {@link DateUtil#getResetDateCurrentWeek()}, as the reset can run shortly before 10 UTC, when that is still last week's.
     */
    public static String currentAwardId() {
        return awardId(LocalDate.now(ZoneOffset.UTC));
    }

    /**
     * The award id of the week a reset moves into.
     */
    public static String awardId(Instant periodStart) {
        return awardId(LocalDate.ofInstant(periodStart, ZoneOffset.UTC));
    }

    static String awardId(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString();
    }

    /**
     * Ranks the weekly competitive CTF stats and saves the winners under the award id, unless that document already
     * exists. Blocks, so call it off the main thread, and before the weekly stats are cleared. Never throws.
     *
     * @return false if the winners couldn't be saved. Having none, or having saved them before, is not a failure
     */
    public static boolean rankAndSave(String awardId) {
        try {
            List<Row> rows = new ArrayList<>();
            Query query = new Query();
            query.fields().include("uuid", "name", "comp_stats.ctf_stats");
            DatabaseManager.playerService.forEach(query, PlayersCollections.WEEKLY, databasePlayer -> {
                CTFStats stats = databasePlayer.getCompStats().getCtfStats();
                if (databasePlayer.getUuid() != null && stats.getPlays() > MIN_PLAYS) {
                    Map<Category, Long> values = new EnumMap<>(Category.class);
                    for (Category category : Category.VALUES) {
                        values.put(category, category.stat.applyAsLong(stats));
                    }
                    rows.add(new Row(databasePlayer.getUuid(), databasePlayer.getName(), stats.getPlays(), values));
                }
            });
            List<Winner> winners = rank(rows);
            if (winners.isEmpty()) {
                ChatUtils.MessageType.TIMINGS.sendMessage("No weekly experience winners for " + awardId);
                return true;
            }
            Document document = new Document("_id", awardId)
                    .append("date", Date.from(Instant.now()))
                    .append("winners", winners.stream().map(WeeklyExperienceAwards::toDocument).toList());
            try {
                DatabaseManager.warlordsDatabase.getCollection(COLLECTION).insertOne(document);
                ChatUtils.MessageType.TIMINGS.sendMessage("Saved " + winners.size() + " weekly experience winners for " + awardId);
            } catch (MongoWriteException e) {
                if (e.getError().getCategory() != ErrorCategory.DUPLICATE_KEY) {
                    throw e;
                }
                ChatUtils.MessageType.TIMINGS.sendMessage("Weekly experience winners for " + awardId + " are already saved, keeping them");
            }
            return true;
        } catch (Exception e) {
            ChatUtils.MessageType.TIMINGS.sendErrorMessage("Could not save the weekly experience winners for " + awardId);
            ChatUtils.MessageType.TIMINGS.sendErrorMessage(e);
            return false;
        }
    }

    private static Document toDocument(Winner winner) {
        return new Document("uuid", winner.uuid().toString())
                .append("name", winner.name())
                .append("total", winner.total())
                .append("awards", winner.placements().stream()
                                        .map(placement -> new Document("category", placement.category().key)
                                                .append("place", placement.place())
                                                .append("experience", placement.experience()))
                                        .toList());
    }

    /**
     * Reads the winners saved under the id, or null if there are none or the document isn't in this shape, as the
     * documents from before may be.
     */
    @Nullable
    static List<Winner> fromDocument(@Nullable Document document) {
        if (document == null || !(document.get("winners") instanceof List<?> winnerDocuments)) {
            return null;
        }
        List<Winner> winners = new ArrayList<>();
        for (Object winnerObject : winnerDocuments) {
            if (!(winnerObject instanceof Document winnerDocument)
                    || !(winnerDocument.get("uuid") instanceof String uuid)
                    || !(winnerDocument.get("awards") instanceof List<?> awards)) {
                return null;
            }
            List<Placement> placements = new ArrayList<>();
            for (Object awardObject : awards) {
                if (!(awardObject instanceof Document award)
                        || !(award.get("place") instanceof Number place)
                        || !(award.get("experience") instanceof Number experience)) {
                    return null;
                }
                Category category = Category.fromKey(award.getString("category"));
                if (category == null) {
                    return null;
                }
                placements.add(new Placement(category, place.intValue(), experience.intValue()));
            }
            try {
                winners.add(new Winner(UUID.fromString(uuid), winnerDocument.getString("name"), placements));
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
        return winners;
    }

    static List<Component> messages(Winner winner) {
        List<Component> messages = new ArrayList<>();
        messages.add(Component.text(SEPARATOR, NamedTextColor.BLUE));
        messages.add(Component.text("Weekly Experience Bonus", NamedTextColor.GREEN));
        messages.add(Component.empty());
        for (Placement placement : winner.placements()) {
            messages.add(Component.textOfChildren(
                    Component.text("#" + placement.place() + ". ", NamedTextColor.YELLOW),
                    Component.text(placement.category().displayName, NamedTextColor.AQUA),
                    Component.text(": ", NamedTextColor.WHITE),
                    Component.text("+", NamedTextColor.DARK_GRAY),
                    Component.text(placement.experience(), NamedTextColor.DARK_AQUA),
                    Component.text(" Universal Experience", NamedTextColor.GOLD)
            ));
        }
        messages.add(Component.textOfChildren(
                Component.text("Total Experience Gain", NamedTextColor.GOLD),
                Component.text(": ", NamedTextColor.WHITE),
                Component.text("+", NamedTextColor.DARK_GRAY),
                Component.text(winner.total(), NamedTextColor.DARK_AQUA)
        ));
        messages.add(Component.text(SEPARATOR, NamedTextColor.BLUE));
        return messages;
    }

    /**
     * Pays the winners saved under the id who haven't been paid yet. Call on the main thread; the winners are read off
     * it. Safe to call again, or while another call is running: a player's experience, message and record of the payment
     * are one change to their document, and the record is checked again on the main thread right before it is made.
     */
    public static void grant(String awardId) {
        Warlords.newChain()
                .asyncFirst(() -> {
                    try {
                        return findUnpaid(awardId);
                    } catch (Exception e) {
                        ChatUtils.MessageType.TIMINGS.sendErrorMessage("Could not read the weekly experience winners for " + awardId);
                        ChatUtils.MessageType.TIMINGS.sendErrorMessage(e);
                        return List.<Winner>of();
                    }
                })
                .syncLast(unpaid -> {
                    if (!unpaid.isEmpty()) {
                        ChatUtils.MessageType.TIMINGS.sendMessage("Giving " + unpaid.size() + " players the weekly experience bonus for " + awardId);
                    }
                    for (Winner winner : unpaid) {
                        DatabaseManager.withPlayer(winner.uuid(), PlayersCollections.LIFETIME, player -> pay(player, winner, awardId));
                    }
                })
                .execute();
    }

    private static List<Winner> findUnpaid(String awardId) {
        MongoCollection<Document> collection = DatabaseManager.warlordsDatabase.getCollection(COLLECTION);
        List<Winner> winners = fromDocument(collection.find(Filters.eq("_id", awardId)).first());
        if (winners == null || winners.isEmpty()) {
            return List.of();
        }
        // only players that exist and aren't paid; this doesn't load or create anyone
        Set<UUID> unpaid = new HashSet<>();
        Query query = new Query(Criteria.where("uuid").in(winners.stream().map(Winner::uuid).toList()));
        query.fields().include("uuid", "last_weekly_experience_award");
        DatabaseManager.playerService.forEach(query, PlayersCollections.LIFETIME, databasePlayer -> {
            if (!awardId.equals(databasePlayer.getLastWeeklyExperienceAward())) {
                unpaid.add(databasePlayer.getUuid());
            }
        });
        return winners.stream().filter(winner -> unpaid.contains(winner.uuid())).toList();
    }

    private static void pay(DatabasePlayer player, Winner winner, String awardId) {
        if (awardId.equals(player.getLastWeeklyExperienceAward())) {
            return;
        }
        player.setExperience(player.getExperience() + winner.total());
        player.setLastWeeklyExperienceAward(awardId);
        // sent now if the player is online, otherwise when they next join
        player.addFutureMessage(FutureMessage.create(messages(winner), true));
        DatabaseManager.queueUpdatePlayerAsync(player);
    }

}
