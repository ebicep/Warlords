package com.ebicep.warlords.database.repositories.events.pojos;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class DatabaseGameEventTest {

    private static final LocalDate JANUARY_FIRST_FRIDAY = LocalDate.of(2027, 1, 1);
    private static final Instant DURING_CHRISTMAS = Instant.parse("2026-12-16T12:00:00Z");

    private static DatabaseGameEvent event(GameEvents event, String start, String end) {
        return new DatabaseGameEvent(event, Instant.parse(start), Instant.parse(end));
    }

    private static DatabaseGameEvent christmas() {
        return event(GameEvents.CHRISTMAS_ADVENT, "2026-12-15T10:00:00Z", "2026-12-31T10:00:00Z");
    }

    @Test
    void januaryEventIsQueuedTheDayAfterChristmasEnds() {
        DatabaseGameEvent december = event(GameEvents.MITHRA, "2026-12-04T10:00:00Z", "2026-12-14T10:00:00Z");
        DatabaseGameEvent next = DatabaseGameEvent.createRotationEvent(List.of(december, christmas()), JANUARY_FIRST_FRIDAY);
        assertNotNull(next);
        assertEquals(GameEvents.ILLUMINA, next.getEvent());
        assertEquals(Instant.parse("2027-01-01T10:00:00Z"), next.getStartDate());
        assertFalse(next.getStartDate().isBefore(christmas().getEndDate()));
    }

    @Test
    void rotationSkipsChristmas() {
        assertFalse(GameEvents.MONTHLY_ROTATION.contains(GameEvents.CHRISTMAS_ADVENT));
        DatabaseGameEvent last = event(GameEvents.LIBRARY_ARCHIVES, "2026-12-04T10:00:00Z", "2026-12-14T10:00:00Z");
        DatabaseGameEvent next = DatabaseGameEvent.createRotationEvent(List.of(last), JANUARY_FIRST_FRIDAY);
        assertNotNull(next);
        assertEquals(GameEvents.BOLTARO, next.getEvent());
    }

    @Test
    void nothingIsQueuedOnOtherDays() {
        assertNull(DatabaseGameEvent.createRotationEvent(List.of(christmas()), LocalDate.of(2026, 12, 31)));
    }

    @Test
    void christmasIsCreatedOncePerYear() {
        DatabaseGameEvent created = DatabaseGameEvent.createChristmasEvent(List.of(), DURING_CHRISTMAS);
        assertNotNull(created);
        assertEquals(christmas().getStartDate(), created.getStartDate());
        assertEquals(christmas().getEndDate(), created.getEndDate());
        assertNull(DatabaseGameEvent.createChristmasEvent(List.of(created), DURING_CHRISTMAS));
    }

    @Test
    void christmasIsNotCreatedOutsideItsDates() {
        assertNull(DatabaseGameEvent.createChristmasEvent(List.of(), Instant.parse("2026-12-15T09:59:59Z")));
        assertNull(DatabaseGameEvent.createChristmasEvent(List.of(), Instant.parse("2026-12-31T10:00:00Z")));
    }

    @Test
    void christmasWaitsForOtherEvents() {
        DatabaseGameEvent running = event(GameEvents.BOLTARO, "2026-12-10T10:00:00Z", "2026-12-20T10:00:00Z");
        DatabaseGameEvent owesRewards = event(GameEvents.BOLTARO, "2026-12-04T10:00:00Z", "2026-12-14T10:00:00Z");
        assertNull(DatabaseGameEvent.createChristmasEvent(List.of(running), DURING_CHRISTMAS));
        assertNull(DatabaseGameEvent.createChristmasEvent(List.of(owesRewards), DURING_CHRISTMAS));
    }

}
