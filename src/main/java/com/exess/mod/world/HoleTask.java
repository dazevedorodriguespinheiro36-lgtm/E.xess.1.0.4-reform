package com.exess.mod.world;

import com.exess.mod.Balance;
import com.exess.mod.world.WorldChangeEvent.Cause;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** Cava um buraco 16x16 (um chunk inteiro) aos poucos, algumas colunas por tick. */
public class HoleTask {
    private static final List<HoleTask> ACTIVE = new ArrayList<>();
    private static final int COLUMNS_PER_TICK = 8;

    private final int x0;
    private final int z0;
    private int index = 0;

    private HoleTask(int x0, int z0) {
        this.x0 = x0;
        this.z0 = z0;
    }

    public static void start(ServerPlayer p) {
        if (!ACTIVE.isEmpty()) {
            return;
        }
        ChunkPos cp = p.chunkPosition();
        ServerLevel level = p.serverLevel();
        int x0 = cp.getMinBlockX();
        int z0 = cp.getMinBlockZ();
        if (!level.hasChunkAt(new BlockPos(x0, 0, z0))) return;
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (int x = x0; x < x0 + 16; x++) {
            for (int z = z0; z < z0 + 16; z++) {
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                minY = Math.min(minY, Math.max(level.getMinBuildHeight() + 1, top - Balance.HOLE_DEPTH));
                maxY = Math.max(maxY, top);
            }
        }
        BlockPos min = new BlockPos(x0 - 2, minY, z0 - 2);
        BlockPos max = new BlockPos(x0 + 17, Math.min(level.getMaxBuildHeight() - 1, maxY + 3), z0 + 17);
        if (!WorldSafety.allowArea(level, min, max, Cause.HOLE, null)
                || !WorldSafety.naturalArea(level, min, max, Set.of())) return;
        ACTIVE.add(new HoleTask(cp.getMinBlockX(), cp.getMinBlockZ()));
    }

    public static void clear() { ACTIVE.clear(); }

    public static void tick(ServerLevel level) {
        Iterator<HoleTask> it = ACTIVE.iterator();
        while (it.hasNext()) {
            HoleTask t = it.next();
            for (int k = 0; k < COLUMNS_PER_TICK && t.index < 256; k++) {
                t.dig(level);
            }
            if (t.index >= 256) {
                it.remove();
            }
        }
    }

    private void dig(ServerLevel level) {
        int x = x0 + (index % 16);
        int z = z0 + (index / 16);
        index++;
        if (!level.hasChunkAt(new BlockPos(x, 64, z))) {
            return;
        }
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        int bottom = Math.max(level.getMinBuildHeight() + 1, top - Balance.HOLE_DEPTH);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = top - 1; y >= bottom; y--) {
            pos.set(x, y, z);
            if (!level.getBlockState(pos).isAir()
                    && WorldSafety.allowChange(level, pos, Blocks.AIR.defaultBlockState(), Cause.HOLE, null)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
        }
    }
}
