package com.ebicep.warlords.game.option.pve.treasurehunt;

import java.util.ArrayList;
import java.util.List;

public class Room {

    private final int width;
    private final int length;
    private final RoomType roomType;
    private final List<RoomConnection> roomConnections;

    public Room(int width, int length, RoomType roomType, List<RoomConnection> roomConnections) {
        this.width = width;
        this.length = length;
        this.roomType = roomType;
        this.roomConnections = List.copyOf(roomConnections);
    }

    public static Room makeSimpleRoom(int width, int length, RoomType type, boolean north, boolean east, boolean south, boolean west) {
        var connections = new ArrayList<RoomConnection>();
        if (north) {
            connections.add(new RoomConnection(width / 2, 0, RoomFace.NORTH));
        }
        if (east) {
            connections.add(new RoomConnection(width - 1, length / 2, RoomFace.EAST));
        }
        if (south) {
            connections.add(new RoomConnection(width / 2, length - 1, RoomFace.SOUTH));
        }
        if (west) {
            connections.add(new RoomConnection(0, length / 2, RoomFace.WEST));
        }
        return new Room(width, length, type, connections);
    }

    public boolean isStraight() {
        return roomConnections.size() == 2 && roomConnections.get(0).getRotation().isOpposite(roomConnections.get(1).getRotation());
    }

    public boolean isCorner() {
        return roomConnections.size() == 2 && !isStraight();
    }

    public boolean isJunction() {
        return roomConnections.size() >= 3;
    }

    public int getWidth() {
        return width;
    }

    public int getLength() {
        return length;
    }

    public List<RoomConnection> getRoomConnections() {
        return roomConnections;
    }

    public RoomType getRoomType() {
        return roomType;
    }
}
