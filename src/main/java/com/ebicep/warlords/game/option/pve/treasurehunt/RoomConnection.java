package com.ebicep.warlords.game.option.pve.treasurehunt;

public class RoomConnection {

    private final int x;
    private final int z;
    private final RoomFace rotation;

    public RoomConnection(int x, int z, RoomFace rotation) {
        this.x = x;
        this.z = z;
        this.rotation = rotation;
    }

    public int getX() {
        return x;
    }

    public int getZ() {
        return z;
    }

    public RoomFace getRotation() {
        return rotation;
    }
}
