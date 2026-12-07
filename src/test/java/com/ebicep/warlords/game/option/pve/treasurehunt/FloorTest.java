package com.ebicep.warlords.game.option.pve.treasurehunt;

import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class FloorTest {

    private static final int SIZE = 1024;
    private static final int ROOMS = 100;
    private static final int TREASURES = 5;

    private static List<Room> dualDescentCatalog() {
        return List.of(
                Room.makeSimpleRoom(16, 16, RoomType.START, true, true, true, true),
                Room.makeSimpleRoom(16, 16, RoomType.END, true, true, true, true),
                Room.makeSimpleRoom(16, 16, RoomType.TREASURE, true, true, true, true),
                Room.makeSimpleRoom(16, 16, RoomType.NORMAL, false, true, false, true),
                Room.makeSimpleRoom(16, 16, RoomType.NORMAL, true, false, true, false),
                Room.makeSimpleRoom(16, 16, RoomType.NORMAL, false, false, true, true),
                Room.makeSimpleRoom(16, 16, RoomType.NORMAL, false, true, true, false),
                Room.makeSimpleRoom(16, 16, RoomType.NORMAL, true, true, true, false),
                Room.makeSimpleRoom(16, 16, RoomType.NORMAL, true, true, true, true),
                Room.makeSimpleRoom(16, 16, RoomType.NORMAL, false, true, true, true),
                Room.makeSimpleRoom(16, 16, RoomType.NORMAL, true, false, true, true),
                Room.makeSimpleRoom(16, 16, RoomType.NORMAL, true, true, false, false),
                Room.makeSimpleRoom(16, 16, RoomType.NORMAL, true, true, false, true),
                Room.makeSimpleRoom(16, 16, RoomType.NORMAL, true, false, false, true),
                Room.makeSimpleRoom(16, 16, RoomType.DEAD_END, false, false, true, false),
                Room.makeSimpleRoom(16, 16, RoomType.DEAD_END, true, false, false, false),
                Room.makeSimpleRoom(16, 16, RoomType.DEAD_END, false, false, false, true),
                Room.makeSimpleRoom(16, 16, RoomType.DEAD_END, false, true, false, false),
                Room.makeSimpleRoom(16, 16, RoomType.TRAP, true, false, true, false),
                Room.makeSimpleRoom(16, 16, RoomType.TRAP, false, true, false, true)
        );
    }

    @Test
    void everyDoorwayLeadsSomewhere() {
        List<Room> catalog = dualDescentCatalog();
        for (long seed = 0; seed < 50; seed++) {
            Floor floor = Floor.generate(SIZE, SIZE, catalog, new Random(seed), ROOMS, TREASURES);
            assertTrue(floor.isValidPattern(), "seed " + seed);
            List<PlacedRoom> rooms = floor.getPlacedRooms();

            Map<RoomType, Long> counts = rooms.stream().collect(Collectors.groupingBy(PlacedRoom::getRoomType, Collectors.counting()));
            assertEquals(1, counts.get(RoomType.START), "seed " + seed);
            assertEquals(1, counts.get(RoomType.END), "seed " + seed);
            assertEquals(TREASURES, counts.get(RoomType.TREASURE), "seed " + seed);
            assertTrue(counts.getOrDefault(RoomType.DEAD_END, 0L) > 0, "seed " + seed);

            for (PlacedRoom room : rooms) {
                assertTrue(catalog.stream().anyMatch(template -> template == room.getRoom()), "seed " + seed);
                assertTrue(room.getX() >= 0 && room.getZ() >= 0 && room.getX() + room.getWidth() <= SIZE && room.getZ() + room.getLength() <= SIZE, "seed " + seed);
                for (RoomConnection connection : room.getRoomConnections()) {
                    assertTrue(room.isMatched(connection, rooms), "loose end on " + room.getRoomType() + " seed " + seed);
                }
                if (room.getRoomType() == RoomType.DEAD_END) {
                    assertEquals(1, room.getRoomConnections().size(), "seed " + seed);
                }
                for (PlacedRoom other : rooms) {
                    assertFalse(other != room && room.overlaps(other), "overlap seed " + seed);
                }
            }
        }
    }

    @Test
    void layoutsAreVaried() {
        List<Room> catalog = dualDescentCatalog();
        Set<String> layouts = new HashSet<>();
        for (long seed = 0; seed < 50; seed++) {
            Floor floor = Floor.generate(SIZE, SIZE, catalog, new Random(seed), ROOMS, TREASURES);
            PlacedRoom start = floor.getPlacedRooms().get(0);
            layouts.add(floor.getPlacedRooms().stream()
                             .map(room -> (room.getX() - start.getX()) + ":" + (room.getZ() - start.getZ()) + ":" + room.getRoomType())
                             .sorted()
                             .collect(Collectors.joining(",")));
        }
        assertTrue(layouts.size() >= 45, "only " + layouts.size() + " distinct layouts");
    }
}
