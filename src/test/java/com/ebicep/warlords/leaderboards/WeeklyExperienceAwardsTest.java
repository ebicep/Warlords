package com.ebicep.warlords.leaderboards;

import com.ebicep.warlords.database.repositories.timings.pojos.Timing;
import com.ebicep.warlords.leaderboards.WeeklyExperienceAwards.Category;
import com.ebicep.warlords.leaderboards.WeeklyExperienceAwards.Placement;
import com.ebicep.warlords.leaderboards.WeeklyExperienceAwards.Row;
import com.ebicep.warlords.leaderboards.WeeklyExperienceAwards.Winner;
import org.bson.Document;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class WeeklyExperienceAwardsTest {

    private static Row row(int plays, Object... categoryValues) {
        Map<Category, Long> values = new EnumMap<>(Category.class);
        for (int i = 0; i < categoryValues.length; i += 2) {
            values.put((Category) categoryValues[i], ((Number) categoryValues[i + 1]).longValue());
        }
        return new Row(UUID.randomUUID(), "player", plays, values);
    }

    private static Winner winner(List<Winner> winners, Row row) {
        return winners.stream().filter(winner -> winner.uuid().equals(row.uuid())).findFirst().orElse(null);
    }

    private static List<Placement> placements(List<Winner> winners, Row row, Category category) {
        Winner winner = winner(winners, row);
        return winner == null ? List.of() : winner.placements().stream().filter(p -> p.category() == category).toList();
    }

    @Test
    void topThreeGetTheirPlaceAmounts() {
        Row first = row(10, Category.WINS, 9);
        Row second = row(10, Category.WINS, 5);
        Row third = row(10, Category.WINS, 2);
        Row fourth = row(10, Category.WINS, 1);
        List<Winner> winners = WeeklyExperienceAwards.rank(List.of(first, second, third, fourth));
        assertEquals(List.of(new Placement(Category.WINS, 1, 1000)), placements(winners, first, Category.WINS));
        assertEquals(List.of(new Placement(Category.WINS, 2, 750)), placements(winners, second, Category.WINS));
        assertEquals(List.of(new Placement(Category.WINS, 3, 500)), placements(winners, third, Category.WINS));
        assertNull(winner(winners, fourth));
    }

    @Test
    void tiedPlayersShareAPlaceAndEachGetItsFullExperience() {
        Row a = row(10, Category.KILLS, 20);
        Row b = row(10, Category.KILLS, 20);
        Row c = row(10, Category.KILLS, 15);
        Row d = row(10, Category.KILLS, 10);
        Row e = row(10, Category.KILLS, 10);
        Row f = row(10, Category.KILLS, 5);
        List<Winner> winners = WeeklyExperienceAwards.rank(List.of(a, b, c, d, e, f));
        assertEquals(850, placements(winners, a, Category.KILLS).get(0).experience());
        assertEquals(850, placements(winners, b, Category.KILLS).get(0).experience());
        // the next place is the next distinct value, not the next rank
        assertEquals(new Placement(Category.KILLS, 2, 600), placements(winners, c, Category.KILLS).get(0));
        assertEquals(new Placement(Category.KILLS, 3, 350), placements(winners, d, Category.KILLS).get(0));
        assertEquals(new Placement(Category.KILLS, 3, 350), placements(winners, e, Category.KILLS).get(0));
        assertNull(winner(winners, f));
    }

    @Test
    void needMoreThanThreePlaysForEveryPlace() {
        Row threePlays = row(3, Category.WINS, 100);
        Row fourPlays = row(4, Category.WINS, 1);
        List<Winner> winners = WeeklyExperienceAwards.rank(List.of(threePlays, fourPlays));
        assertNull(winner(winners, threePlays));
        // the best eligible player is first even with a low value
        assertEquals(new Placement(Category.WINS, 1, 1000), placements(winners, fourPlays, Category.WINS).get(0));
    }

    @Test
    void zeroValuesWinNothing() {
        Row zero = row(10, Category.WINS, 0, Category.LOSSES, 0);
        Row one = row(10, Category.WINS, 1);
        List<Winner> winners = WeeklyExperienceAwards.rank(List.of(zero, one));
        assertNull(winner(winners, zero));
        assertEquals(1, placements(winners, one, Category.WINS).size());
    }

    @Test
    void fewerThanThreePlaces() {
        Row only = row(10, Category.ASSISTS, 7);
        List<Winner> winners = WeeklyExperienceAwards.rank(List.of(only));
        assertEquals(1, winners.size());
        assertEquals(List.of(new Placement(Category.ASSISTS, 1, 850)), winner(winners, only).placements());
    }

    @Test
    void noRowsNoWinners() {
        assertTrue(WeeklyExperienceAwards.rank(List.of()).isEmpty());
    }

    @Test
    void severalCategoriesSumForOnePlayer() {
        Row star = row(10, Category.WINS, 9, Category.KILLS, 30, Category.FLAGS_CAPTURED, 4);
        Row other = row(10, Category.WINS, 8, Category.KILLS, 31);
        List<Winner> winners = WeeklyExperienceAwards.rank(List.of(star, other));
        // 1000 + 600 (2nd kills) + 600 (1st flags)
        assertEquals(2200, winner(winners, star).total());
        assertEquals(3, winner(winners, star).placements().size());
        // 750 + 850
        assertEquals(1600, winner(winners, other).total());
    }

    @Test
    void savedWinnersAreReadBack() {
        Row star = row(10, Category.WINS, 9, Category.DHP_PER_GAME, 5);
        List<Winner> winners = WeeklyExperienceAwards.rank(List.of(star));
        Document document = new Document("winners", winners.stream()
                .map(winner -> new Document("uuid", winner.uuid().toString())
                        .append("name", winner.name())
                        .append("awards", winner.placements().stream()
                                                .map(p -> new Document("category", p.category().key).append("place", p.place()).append("experience", p.experience()))
                                                .toList()))
                .toList());
        assertEquals(winners, WeeklyExperienceAwards.fromDocument(document));
        assertEquals(winners.get(0).placements().size() + 5, WeeklyExperienceAwards.messages(winners.get(0)).size());
    }

    @Test
    void noDocumentNoWinners() {
        assertTrue(WeeklyExperienceAwards.fromDocument(null).isEmpty());
    }

    @Test
    void documentsOfAnotherShapeThrow() {
        assertThrows(NullPointerException.class, () -> WeeklyExperienceAwards.fromDocument(new Document("wins", new Document("name", "Wins"))));
        assertThrows(IllegalArgumentException.class, () -> WeeklyExperienceAwards.fromDocument(
                new Document("winners", List.of(new Document("uuid", "not a uuid").append("awards", List.of())))
        ));
        Document unknownCategory = new Document("winners", List.of(new Document("uuid", UUID.randomUUID().toString())
                .append("awards", List.of(new Document("category", "flags_eaten").append("place", 1).append("experience", 1)))));
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class, () -> WeeklyExperienceAwards.fromDocument(unknownCategory));
        assertEquals("Unknown weekly experience category: flags_eaten", thrown.getMessage());
    }

    @Test
    void awardIdIsTheWeeksMonday() {
        assertEquals("2026-12-07", WeeklyExperienceAwards.awardId(Instant.parse("2026-12-07T10:00:00Z")));
        assertEquals("2026-12-07", WeeklyExperienceAwards.awardId(Instant.parse("2026-12-13T23:59:00Z")));
        assertEquals("2026-12-14", WeeklyExperienceAwards.awardId(Instant.parse("2026-12-14T10:00:00Z")));
    }

    @Test
    void theAwardWeekRollsWithTheReset() {
        assertEquals("2026-12-07", WeeklyExperienceAwards.awardId(Timing.WEEKLY.resetPeriodStart(Instant.parse("2026-12-14T09:49:00Z"))));
        assertEquals("2026-12-14", WeeklyExperienceAwards.awardId(Timing.WEEKLY.resetPeriodStart(Instant.parse("2026-12-14T09:50:00Z"))));
    }

}
