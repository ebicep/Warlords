package com.ebicep.warlords.leaderboards;

import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * The board definitions and results the site worker writes to {@code WarlordsSite}. The worker owns what boards exist and
 * how they are ranked; the server only shows them. Field names match {@code packages/leaderboards/src/game-boards.ts} and
 * {@code apps/worker/src/game-leaderboard-sync.ts} in the site repo.
 */
public final class GameLeaderboardModel {

    private GameLeaderboardModel() {
    }

    /**
     * The definitions doc. Its {@code updatedAt} changes when a worker sync finishes, because the worker writes it last.
     */
    public record Meta(Instant updatedAt, List<Window> windows, List<GameType> gameTypes, Layout layout) {

        static Meta fromDocument(Document document) {
            Date updatedAt = document.getDate("updatedAt");
            return new Meta(
                    updatedAt == null ? Instant.EPOCH : updatedAt.toInstant(),
                    list(document, "windows", Window::fromDocument),
                    list(document, "gameTypes", GameType::fromDocument),
                    new Layout(list(document, "spots", Spot::fromDocument), list(document, "switchers", Switcher::fromDocument))
            );
        }
    }

    /**
     * Where the holograms go. Records compare by value, so an equal layout means the holograms can stay.
     */
    public record Layout(List<Spot> spots, List<Switcher> switchers) {
    }

    /**
     * A place a board can be shown. Boards name it in {@link Board#slot()}.
     */
    public record Spot(String name, String world, double x, double y, double z) {

        static Spot fromDocument(Document document) {
            return new Spot(document.getString("name"), document.getString("world"), number(document, "x"), number(document, "y"), number(document, "z"));
        }
    }

    /**
     * Where a switcher stands. {@code kind} is {@code GAME_TYPE}, {@code CATEGORY}, {@code TIME} or {@code PAGE}.
     */
    public record Switcher(String kind, String world, double x, double y, double z) {

        static Switcher fromDocument(Document document) {
            return new Switcher(document.getString("kind"), document.getString("world"), number(document, "x"), number(document, "y"), number(document, "z"));
        }
    }

    /**
     * A time window, such as lifetime or the current season. {@code key} is what board and rank docs are stored under.
     */
    public record Window(String key, String label) {

        static Window fromDocument(Document document) {
            return new Window(document.getString("key"), document.getString("label"));
        }
    }

    public record GameType(String id, String label, String shortName, String subtitle, List<Category> categories) {

        private static final Set<String> PVE_IDS = Set.of("pve", "wd", "ons");

        public boolean isPve() {
            return PVE_IDS.contains(id);
        }

        static GameType fromDocument(Document document) {
            return new GameType(
                    document.getString("id"),
                    document.getString("label"),
                    document.getString("shortName"),
                    document.getString("subtitle"),
                    list(document, "categories", Category::fromDocument)
            );
        }
    }

    public record Category(String id, String label, String shortName, List<Board> boards) {

        static Category fromDocument(Document document) {
            return new Category(
                    document.getString("id"),
                    document.getString("label"),
                    document.getString("shortName"),
                    list(document, "boards", Board::fromDocument)
            );
        }
    }

    /**
     * One board. {@code slot} is the {@link Spot#name()} of the place it is shown.
     */
    public record Board(String id, String title, String slot, Format format) {

        static Board fromDocument(Document document) {
            return new Board(
                    document.getString("id"),
                    document.getString("title"),
                    document.getString("slot"),
                    Format.fromId(document.getString("format"))
            );
        }

        /**
         * The key board and rank docs use, {@code gameType/category/board}.
         */
        public String key(GameType gameType, Category category) {
            return gameType.id() + "/" + category.id() + "/" + id;
        }
    }

    public enum Format {
        NUMBER,
        /**
         * A 0-1 ratio.
         */
        PERCENT,
        /**
         * Ticks.
         */
        DURATION;

        static Format fromId(String id) {
            if (id == null) {
                return NUMBER;
            }
            return switch (id) {
                case "percent" -> PERCENT;
                case "duration" -> DURATION;
                default -> NUMBER;
            };
        }
    }

    /**
     * One player on a board's top list.
     */
    public record Entry(String uuid, String name, double value) {

        static Entry fromDocument(Document document) {
            return new Entry(document.getString("uuid"), document.getString("name"), number(document, "value"));
        }
    }

    /**
     * One board's top players in one window. {@code total} is how many players were ranked.
     */
    public record BoardResult(List<Entry> entries, int total) {

        static BoardResult fromDocument(Document document) {
            return new BoardResult(list(document, "entries", Entry::fromDocument), (int) number(document, "total"));
        }
    }

    /**
     * A player's place on one board. {@code rank} starts at 1.
     */
    public record Rank(int rank, double value) {

        static Rank fromDocument(Document document) {
            return new Rank((int) number(document, "rank"), number(document, "value"));
        }
    }

    static double number(Document document, String key) {
        Object value = document.get(key);
        return value instanceof Number number ? number.doubleValue() : 0;
    }

    static <T> List<T> list(Document document, String key, Function<Document, T> mapper) {
        List<T> result = new ArrayList<>();
        for (Object value : document.getList(key, Object.class, List.of())) {
            if (value instanceof Document child) {
                result.add(mapper.apply(child));
            }
        }
        return result;
    }
}
