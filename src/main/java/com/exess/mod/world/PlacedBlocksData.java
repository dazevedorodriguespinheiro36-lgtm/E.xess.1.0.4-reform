package com.exess.mod.world;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Tracks player placements, including natural-looking blocks and marker materials. */
public class PlacedBlocksData extends SavedData {
    private final Set<Long> positions = new HashSet<>();

    public static PlacedBlocksData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(PlacedBlocksData::load, PlacedBlocksData::new, "exess_placed_blocks");
    }

    public static PlacedBlocksData load(CompoundTag tag) {
        PlacedBlocksData data = new PlacedBlocksData();
        for (long pos : tag.getLongArray("positions")) {
            data.positions.add(pos);
        }
        return data;
    }

    public boolean contains(BlockPos pos) { return positions.contains(pos.asLong()); }

    public void add(BlockPos pos) {
        if (positions.add(pos.asLong())) setDirty();
    }

    public void remove(BlockPos pos) {
        if (positions.remove(pos.asLong())) setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        long[] values = new long[positions.size()];
        int i = 0;
        for (long pos : positions) values[i++] = pos;
        tag.putLongArray("positions", values);
        return tag;
    }
}
