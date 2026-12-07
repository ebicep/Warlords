package com.ebicep.warlords.game.option.pve.treasurehunt;

public enum RoomFace {

    NORTH(0, -1),
    EAST(1, 0),
    SOUTH(0, 1),
    WEST(-1, 0);

    private final int x;
    private final int z;

    RoomFace(int x, int z) {
        this.x = x;
        this.z = z;
    }

    public RoomFace opposite() {
        return switch (this) {
            case NORTH -> SOUTH;
            case EAST -> WEST;
            case SOUTH -> NORTH;
            case WEST -> EAST;
        };
    }

    public boolean isOpposite(RoomFace roomFace) {
        return roomFace == opposite();
    }

    public int getX() {
        return x;
    }

    public int getZ() {
        return z;
    }
}
