package com.ebicep.warlords.game.option.pve.treasurehunt;

import java.util.List;

public class PlacedRoom {

    private final int x;
    private final int z;
    private final Room room;

    public PlacedRoom(int x, int z, Room room) {
        this.x = x;
        this.z = z;
        this.room = room;
    }

    public static PlacedRoom attachedTo(PlacedRoom anchor, RoomConnection anchorConnection, Room room, RoomConnection roomConnection) {
        return new PlacedRoom(
                anchor.doorX(anchorConnection) - roomConnection.getX(),
                anchor.doorZ(anchorConnection) - roomConnection.getZ(),
                room
        );
    }

    public int doorX(RoomConnection connection) {
        return x + connection.getX() + connection.getRotation().getX();
    }

    public int doorZ(RoomConnection connection) {
        return z + connection.getZ() + connection.getRotation().getZ();
    }

    public boolean hasConnectorAt(int worldX, int worldZ, RoomFace face) {
        return room.getRoomConnections().stream().anyMatch(connection ->
                connection.getRotation() == face &&
                        x + connection.getX() == worldX &&
                        z + connection.getZ() == worldZ
        );
    }

    public boolean isMatched(RoomConnection connection, List<PlacedRoom> others) {
        int doorX = doorX(connection);
        int doorZ = doorZ(connection);
        RoomFace facing = connection.getRotation().opposite();
        return others.stream().anyMatch(other -> other != this && other.hasConnectorAt(doorX, doorZ, facing));
    }

    public boolean contains(int worldX, int worldZ) {
        return worldX >= x && worldX < x + getWidth() && worldZ >= z && worldZ < z + getLength();
    }

    public boolean overlaps(PlacedRoom other) {
        return x < other.x + other.getWidth() &&
                other.x < x + getWidth() &&
                z < other.z + other.getLength() &&
                other.z < z + getLength();
    }

    public double centerX() {
        return x + getWidth() / 2.0;
    }

    public double centerZ() {
        return z + getLength() / 2.0;
    }

    public int getX() {
        return x;
    }

    public int getZ() {
        return z;
    }

    public int getWidth() {
        return room.getWidth();
    }

    public int getLength() {
        return room.getLength();
    }

    public RoomType getRoomType() {
        return room.getRoomType();
    }

    public List<RoomConnection> getRoomConnections() {
        return room.getRoomConnections();
    }

    public Room getRoom() {
        return room;
    }
}
