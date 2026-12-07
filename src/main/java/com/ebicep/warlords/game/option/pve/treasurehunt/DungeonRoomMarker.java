package com.ebicep.warlords.game.option.pve.treasurehunt;

import com.ebicep.warlords.game.option.MarkerOption;
import com.ebicep.warlords.game.option.Option;
import com.ebicep.warlords.game.option.marker.GameMarker;
import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.MaxChangedBlocksException;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.WorldEditException;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.function.operation.ForwardExtentCopy;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.world.block.BlockTypes;
import org.bukkit.World;

public interface DungeonRoomMarker extends GameMarker {

    static DungeonRoomMarker create(
            World world,
            int x1,
            int y1,
            int z1,
            int x2,
            int y2,
            int z2,
            RoomType type,
            boolean north,
            boolean east,
            boolean south,
            boolean west
    ) {
        int dx = Math.abs(x2 - x1);
        int dy = Math.abs(y2 - y1);
        int dz = Math.abs(z2 - z1);
        BlockVector3 min = BlockVector3.at(Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2));
        BlockVector3 max = min.add(dx, dy, dz);
        Room room = Room.makeSimpleRoom(dx + 1, dz + 1, type, north, east, south, west);
        var weWorld = BukkitAdapter.adapt(world);

        return new DungeonRoomMarker() {
            @Override
            public Room getRoom() {
                return room;
            }

            @Override
            public void renderInWorld(int x, int y, int z) {
                try (EditSession editSession = WorldEdit.getInstance().newEditSession(weWorld)) {
                    ForwardExtentCopy copy = new ForwardExtentCopy(weWorld, new CuboidRegion(min, max), min, editSession, BlockVector3.at(x, y, z));
                    Operations.complete(copy);
                } catch (WorldEditException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public void clearInWorld(int x, int y, int z) {
                BlockVector3 destination = BlockVector3.at(x, y, z);
                try (EditSession editSession = WorldEdit.getInstance().newEditSession(weWorld)) {
                    editSession.setBlocks(new CuboidRegion(destination, destination.add(dx, dy, dz)), BlockTypes.AIR.getDefaultState());
                } catch (MaxChangedBlocksException e) {
                    throw new RuntimeException(e);
                }
            }
        };
    }

    Room getRoom();

    void renderInWorld(int x, int y, int z);

    void clearInWorld(int x, int y, int z);

    default Option asOption() {
        return new MarkerOption(this);
    }
}
