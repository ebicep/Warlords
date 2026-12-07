package com.ebicep.warlords.game.option.pve.treasurehunt;

import java.util.*;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;

public class Floor {

    private static final int MAX_ATTEMPTS = 20;
    private static final int KEEP_OUT = 1;
    private static final double START_JITTER = 0.1;
    private static final double CONTINUE_CHANCE = 0.55;
    private static final double DEPTH_SPREAD = 0.15;
    private static final double STRAIGHT_WEIGHT = 1.0;
    private static final double CORNER_WEIGHT = 0.9;
    private static final double JUNCTION_WEIGHT = 0.45;
    private static final double TRAP_RATE = 0.06;
    private static final int TRAP_MIN_DEPTH = 4;
    private static final double END_DEPTH_PERCENTILE = 0.25;
    private static final int MAX_TREASURE_SPUR = 4;

    private final List<PlacedRoom> placedRooms;
    private final boolean isValidPattern;

    private Floor(List<PlacedRoom> placedRooms, boolean isValidPattern) {
        this.placedRooms = placedRooms;
        this.isValidPattern = isValidPattern;
    }

    public static Floor generate(int maxWidth, int maxLength, List<Room> rooms, Random random, int amountOfRooms, int treasureCount) {
        Catalog catalog = Catalog.of(rooms, treasureCount > 0);
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            List<PlacedRoom> layout = new Generator(maxWidth, maxLength, catalog, random).run(amountOfRooms, treasureCount);
            if (layout != null) {
                return new Floor(List.copyOf(layout), true);
            }
        }
        return new Floor(List.of(), false);
    }

    public boolean isValidPattern() {
        return isValidPattern;
    }

    public List<PlacedRoom> getPlacedRooms() {
        return placedRooms;
    }

    private record Catalog(
            List<Room> start,
            List<Room> normal,
            List<Room> trap,
            List<Room> end,
            List<Room> treasure,
            Map<RoomFace, List<Room>> deadEnds
    ) {

        static Catalog of(List<Room> rooms, boolean needsTreasure) {
            Map<RoomType, List<Room>> byType = rooms.stream().collect(Collectors.groupingBy(Room::getRoomType));
            Map<RoomFace, List<Room>> deadEnds = new EnumMap<>(RoomFace.class);
            for (Room room : byType.getOrDefault(RoomType.DEAD_END, List.of())) {
                if (room.getRoomConnections().size() == 1) {
                    deadEnds.computeIfAbsent(room.getRoomConnections().get(0).getRotation(), face -> new ArrayList<>()).add(room);
                }
            }
            Catalog catalog = new Catalog(
                    byType.getOrDefault(RoomType.START, List.of()),
                    passages(byType.get(RoomType.NORMAL)),
                    passages(byType.get(RoomType.TRAP)),
                    byType.getOrDefault(RoomType.END, List.of()),
                    byType.getOrDefault(RoomType.TREASURE, List.of()),
                    deadEnds
            );
            require(!catalog.start.isEmpty(), "a START room");
            require(!catalog.normal.isEmpty(), "a NORMAL room with at least 2 exits");
            require(!catalog.end.isEmpty(), "an END room");
            require(!needsTreasure || !catalog.treasure.isEmpty(), "a TREASURE room");
            for (RoomFace face : RoomFace.values()) {
                require(deadEnds.containsKey(face), "a DEAD_END room with a single " + face + " exit");
            }
            return catalog;
        }

        private static List<Room> passages(List<Room> rooms) {
            return rooms == null ? List.of() : rooms.stream().filter(room -> room.getRoomConnections().size() >= 2).toList();
        }

        private static void require(boolean condition, String missing) {
            if (!condition) {
                throw new IllegalStateException("Dungeon room catalog is missing " + missing);
            }
        }
    }

    private static final class Socket {

        private final PlacedRoom owner;
        private final RoomConnection connection;
        private final PlacedRoom reservation;
        private final int depth;
        private boolean exhausted;

        private Socket(PlacedRoom owner, RoomConnection connection, PlacedRoom reservation, int depth) {
            this.owner = owner;
            this.connection = connection;
            this.reservation = reservation;
            this.depth = depth;
        }

        private boolean isClosedBy(PlacedRoom room) {
            return room.hasConnectorAt(owner.doorX(connection), owner.doorZ(connection), connection.getRotation().opposite());
        }
    }

    private record Weighted<T>(T item, double key) {
    }

    private static final class Generator {

        private final int maxWidth;
        private final int maxLength;
        private final Catalog catalog;
        private final Random random;
        private final List<PlacedRoom> placed = new ArrayList<>();
        private final List<Socket> sockets = new ArrayList<>();

        private Generator(int maxWidth, int maxLength, Catalog catalog, Random random) {
            this.maxWidth = maxWidth;
            this.maxLength = maxLength;
            this.catalog = catalog;
            this.random = random;
        }

        private List<PlacedRoom> run(int amountOfRooms, int treasureCount) {
            if (!placeStart()) {
                return null;
            }
            grow(amountOfRooms);
            if (!placeEnd()) {
                return null;
            }
            for (int i = 0; i < treasureCount; i++) {
                if (!placeTreasure()) {
                    return null;
                }
            }
            for (Socket socket : sockets) {
                placed.add(socket.reservation);
            }
            return placed;
        }

        private boolean placeStart() {
            int jitterX = (int) (maxWidth * START_JITTER);
            int jitterZ = (int) (maxLength * START_JITTER);
            for (Room room : shuffled(catalog.start)) {
                PlacedRoom start = new PlacedRoom(
                        (maxWidth - room.getWidth()) / 2 + random.nextInt(2 * jitterX + 1) - jitterX,
                        (maxLength - room.getLength()) / 2 + random.nextInt(2 * jitterZ + 1) - jitterZ,
                        room
                );
                if (tryCommit(start, 0) != null) {
                    return true;
                }
            }
            return false;
        }

        private void grow(int amountOfRooms) {
            List<Socket> recent = List.of();
            int grown = 0;
            while (grown < amountOfRooms) {
                List<Socket> growable = sockets.stream().filter(socket -> !socket.exhausted).toList();
                if (growable.isEmpty()) {
                    return;
                }
                Socket socket = pickGrowthSocket(growable, recent);
                List<Socket> opened = null;
                if (socket.depth >= TRAP_MIN_DEPTH && !catalog.trap.isEmpty() && random.nextDouble() < TRAP_RATE) {
                    opened = attach(socket, catalog.trap);
                }
                if (opened == null) {
                    opened = attach(socket, catalog.normal);
                }
                if (opened == null) {
                    socket.exhausted = true;
                    continue;
                }
                recent = opened;
                grown++;
            }
        }

        private Socket pickGrowthSocket(List<Socket> growable, List<Socket> recent) {
            List<Socket> continuing = recent.stream().filter(socket -> !socket.exhausted && sockets.contains(socket)).toList();
            if (!continuing.isEmpty() && random.nextDouble() < CONTINUE_CHANCE) {
                return continuing.get(random.nextInt(continuing.size()));
            }
            return weightedOrder(growable, socket -> 1 + socket.depth * DEPTH_SPREAD).get(0);
        }

        private boolean placeEnd() {
            List<Socket> byDepth = sockets.stream().sorted(Comparator.comparingInt((Socket socket) -> socket.depth).reversed()).toList();
            int deepest = Math.max(1, (int) Math.ceil(byDepth.size() * END_DEPTH_PERCENTILE));
            List<Socket> order = new ArrayList<>(shuffled(byDepth.subList(0, Math.min(deepest, byDepth.size()))));
            order.addAll(byDepth.subList(Math.min(deepest, byDepth.size()), byDepth.size()));
            for (Socket socket : order) {
                if (attach(socket, catalog.end) != null) {
                    return true;
                }
            }
            return false;
        }

        private boolean placeTreasure() {
            List<Socket> origins = new ArrayList<>(shuffled(sockets));
            origins.sort(Comparator.comparingInt(socket -> isGoalRoom(socket.owner) ? 1 : 0));
            for (Socket origin : origins) {
                if (!sockets.contains(origin)) {
                    continue;
                }
                Socket tip = origin;
                int spur = random.nextInt(MAX_TREASURE_SPUR + 1);
                for (int i = 0; i < spur && tip != null; i++) {
                    List<Socket> opened = attach(tip, catalog.normal);
                    if (opened == null) {
                        break;
                    }
                    tip = opened.isEmpty() ? null : opened.get(random.nextInt(opened.size()));
                }
                if (tip != null && attach(tip, catalog.treasure) != null) {
                    return true;
                }
            }
            return false;
        }

        private List<Socket> attach(Socket socket, List<Room> pool) {
            RoomFace facing = socket.connection.getRotation().opposite();
            List<PlacedRoom> candidates = new ArrayList<>();
            for (Room room : pool) {
                for (RoomConnection connection : room.getRoomConnections()) {
                    if (connection.getRotation() == facing) {
                        candidates.add(PlacedRoom.attachedTo(socket.owner, socket.connection, room, connection));
                    }
                }
            }
            for (PlacedRoom candidate : weightedOrder(candidates, candidate -> shapeWeight(candidate.getRoom()))) {
                List<Socket> opened = tryCommit(candidate, socket.depth);
                if (opened != null) {
                    return opened;
                }
            }
            return null;
        }

        private List<Socket> tryCommit(PlacedRoom candidate, int depth) {
            if (!inBounds(candidate)) {
                return null;
            }
            List<Socket> closed = sockets.stream().filter(socket -> socket.isClosedBy(candidate)).toList();
            List<PlacedRoom> obstacles = new ArrayList<>(placed);
            for (Socket socket : sockets) {
                if (!closed.contains(socket)) {
                    obstacles.add(socket.reservation);
                }
            }
            if (!fitsAmong(candidate, obstacles)) {
                return null;
            }
            obstacles.add(candidate);
            List<Socket> opened = new ArrayList<>();
            for (RoomConnection connection : candidate.getRoomConnections()) {
                if (candidate.isMatched(connection, placed)) {
                    continue;
                }
                PlacedRoom reservation = reserveDeadEnd(candidate, connection, obstacles);
                if (reservation == null) {
                    return null;
                }
                obstacles.add(reservation);
                opened.add(new Socket(candidate, connection, reservation, depth + 1));
            }
            placed.add(candidate);
            sockets.removeAll(closed);
            sockets.addAll(opened);
            return opened;
        }

        private PlacedRoom reserveDeadEnd(PlacedRoom owner, RoomConnection connection, List<PlacedRoom> obstacles) {
            for (Room room : shuffled(catalog.deadEnds.get(connection.getRotation().opposite()))) {
                PlacedRoom deadEnd = PlacedRoom.attachedTo(owner, connection, room, room.getRoomConnections().get(0));
                if (inBounds(deadEnd) && fitsAmong(deadEnd, obstacles)) {
                    return deadEnd;
                }
            }
            return null;
        }

        private boolean inBounds(PlacedRoom room) {
            return room.getX() >= 0 &&
                    room.getZ() >= 0 &&
                    room.getX() + room.getWidth() <= maxWidth &&
                    room.getZ() + room.getLength() <= maxLength;
        }

        private <T> List<T> shuffled(List<T> items) {
            List<T> copy = new ArrayList<>(items);
            Collections.shuffle(copy, random);
            return copy;
        }

        private <T> List<T> weightedOrder(List<T> items, ToDoubleFunction<T> weight) {
            return items.stream()
                        .map(item -> new Weighted<>(item, Math.log(random.nextDouble()) / weight.applyAsDouble(item)))
                        .sorted(Comparator.comparingDouble((Weighted<T> weighted) -> weighted.key()).reversed())
                        .map(Weighted::item)
                        .toList();
        }
    }

    private static boolean isGoalRoom(PlacedRoom room) {
        return room.getRoomType() == RoomType.END || room.getRoomType() == RoomType.TREASURE;
    }

    private static double shapeWeight(Room room) {
        if (room.isStraight()) {
            return STRAIGHT_WEIGHT;
        }
        if (room.isCorner()) {
            return CORNER_WEIGHT;
        }
        if (room.isJunction()) {
            return JUNCTION_WEIGHT;
        }
        return 1;
    }

    private static boolean fitsAmong(PlacedRoom candidate, List<PlacedRoom> obstacles) {
        for (PlacedRoom other : obstacles) {
            if (!compatible(candidate, other)) {
                return false;
            }
        }
        return true;
    }

    private static boolean compatible(PlacedRoom a, PlacedRoom b) {
        if (a.overlaps(b)) {
            return false;
        }
        Boolean aIntoB = doorsInto(a, b);
        Boolean bIntoA = doorsInto(b, a);
        if (aIntoB == Boolean.FALSE || bIntoA == Boolean.FALSE) {
            return false;
        }
        if (aIntoB != null || bIntoA != null) {
            return true;
        }
        return gap(a, b) >= KEEP_OUT || touchAtCorner(a, b);
    }

    private static Boolean doorsInto(PlacedRoom from, PlacedRoom to) {
        Boolean result = null;
        for (RoomConnection connection : from.getRoomConnections()) {
            int doorX = from.doorX(connection);
            int doorZ = from.doorZ(connection);
            if (!to.contains(doorX, doorZ)) {
                continue;
            }
            if (!to.hasConnectorAt(doorX, doorZ, connection.getRotation().opposite())) {
                return false;
            }
            result = true;
        }
        return result;
    }

    private static int gap(PlacedRoom a, PlacedRoom b) {
        return Math.max(
                separation(a.getX(), a.getX() + a.getWidth() - 1, b.getX(), b.getX() + b.getWidth() - 1),
                separation(a.getZ(), a.getZ() + a.getLength() - 1, b.getZ(), b.getZ() + b.getLength() - 1)
        );
    }

    private static boolean touchAtCorner(PlacedRoom a, PlacedRoom b) {
        boolean xAdjacent = a.getX() + a.getWidth() == b.getX() || b.getX() + b.getWidth() == a.getX();
        boolean zAdjacent = a.getZ() + a.getLength() == b.getZ() || b.getZ() + b.getLength() == a.getZ();
        return xAdjacent && zAdjacent;
    }

    private static int separation(int a1, int a2, int b1, int b2) {
        if (a2 < b1) {
            return b1 - a2 - 1;
        }
        if (b2 < a1) {
            return a1 - b2 - 1;
        }
        return 0;
    }
}
