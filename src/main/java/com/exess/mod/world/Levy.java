package com.exess.mod.world;

import com.exess.mod.ExessMod;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.tags.BlockTags;

/** A dimensao Levy Evil e as viagens de/para ela. */
public class Levy {
    private static final int SEARCH_RADIUS = 64;
    private static final int SEARCH_STEP = 4;
    // Bound synchronous generation if the destination is mostly ocean or unsafe.
    private static final int MAX_CHUNKS_TO_LOAD = 16;
    public static final ResourceKey<Level> LEVY =
            ResourceKey.create(Registries.DIMENSION, new ResourceLocation(ExessMod.MODID, "levy_evil"));

    /** Se o jogador esta no Overworld vai para a Levy Evil; se esta na Levy Evil volta. */
    public static void travel(ServerPlayer p) {
        MinecraftServer server = p.server;
        boolean toLevy = p.level().dimension() != LEVY;
        ServerLevel dest = server.getLevel(toLevy ? LEVY : Level.OVERWORLD);
        if (dest == null) {
            p.displayClientMessage(Component.literal("A dimensao Levy Evil nao carregou."), false);
            return;
        }
        ExessData data = ExessData.get(server.overworld());
        String id = p.getUUID().toString();
        BlockPos target;
        if (toLevy) {
            target = safeSpot(dest, Mth.floor(p.getX()), Mth.floor(p.getZ()));
        } else if (data.timer("ret_x_" + id, 0L) != 0L) {
            double x = Double.longBitsToDouble(data.timer("ret_x_" + id, 0L));
            double z = Double.longBitsToDouble(data.timer("ret_z_" + id, 0L));
            target = safeSpot(dest, Mth.floor(x), Mth.floor(z));
        } else {
            BlockPos sp = dest.getSharedSpawnPos();
            target = safeSpot(dest, sp.getX(), sp.getZ());
        }
        if (target == null) {
            p.displayClientMessage(Component.literal("Nao foi encontrado um local seguro para o teleporte."), false);
            return;
        }
        if (toLevy) {
            data.setTimer("ret_x_" + id, Double.doubleToRawLongBits(p.getX()));
            data.setTimer("ret_y_" + id, Double.doubleToRawLongBits(p.getY()));
            data.setTimer("ret_z_" + id, Double.doubleToRawLongBits(p.getZ()));
        }
        p.fallDistance = 0.0F;
        p.teleportTo(dest, target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D, p.getYRot(), p.getXRot());
    }

    /**
     * Find a dry, solid surface with two empty blocks above it.
     * Height queries on unloaded chunks can return the minimum build height.
     * Load each destination chunk before reading its heightmap.
     */
    @Nullable
    public static BlockPos safeSpot(ServerLevel level, int x, int z) {
        Map<Long, LevelChunk> chunks = new HashMap<>();
        BlockPos candidate = safeColumn(level, x, z, chunks);
        if (candidate != null) return candidate;
        for (int radius = SEARCH_STEP; radius <= SEARCH_RADIUS; radius += SEARCH_STEP) {
            for (int dx = -radius; dx <= radius; dx += SEARCH_STEP) {
                candidate = safeColumn(level, x + dx, z - radius, chunks);
                if (candidate != null) return candidate;
                candidate = safeColumn(level, x + dx, z + radius, chunks);
                if (candidate != null) return candidate;
            }
            for (int dz = -radius + SEARCH_STEP; dz < radius; dz += SEARCH_STEP) {
                candidate = safeColumn(level, x - radius, z + dz, chunks);
                if (candidate != null) return candidate;
                candidate = safeColumn(level, x + radius, z + dz, chunks);
                if (candidate != null) return candidate;
            }
        }
        return null;
    }

    @Nullable
    private static BlockPos safeColumn(ServerLevel level, int x, int z, Map<Long, LevelChunk> chunks) {
        if (!level.getWorldBorder().isWithinBounds(x + 0.5D, z + 0.5D)) return null;
        int cx = Math.floorDiv(x, 16);
        int cz = Math.floorDiv(z, 16);
        long key = ChunkPos.asLong(cx, cz);
        LevelChunk chunk = chunks.get(key);
        if (chunk == null) {
            if (chunks.size() >= MAX_CHUNKS_TO_LOAD) return null;
            chunk = level.getChunk(cx, cz);
            chunks.put(key, chunk);
        }

        // ChunkAccess.getHeight returns the highest matching block, so feet go one above.
        int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15) + 1;
        if (y <= level.getMinBuildHeight() || y + 1 >= level.getMaxBuildHeight()) return null;
        BlockPos feet = new BlockPos(x, y, z);
        BlockPos floor = feet.below();
        BlockState ground = level.getBlockState(floor);
        if (!ground.getFluidState().isEmpty() || !ground.isFaceSturdy(level, floor, Direction.UP)
                || ground.is(BlockTags.LOGS) || ground.is(BlockTags.LEAVES)
                || ground.is(Blocks.MAGMA_BLOCK) || ground.is(Blocks.CACTUS)
                || ground.is(Blocks.POWDER_SNOW) || ground.is(Blocks.CAMPFIRE)
                || ground.is(Blocks.SOUL_CAMPFIRE) || ground.is(Blocks.SWEET_BERRY_BUSH)
                || ground.is(Blocks.WITHER_ROSE)) return null;
        if (!level.getBlockState(feet).isAir() || !level.getBlockState(feet.above()).isAir()
                || !level.getFluidState(feet).isEmpty() || !level.getFluidState(feet.above()).isEmpty()) return null;
        AABB space = new AABB(x + 0.2D, y, z + 0.2D, x + 0.8D, y + 2.0D, z + 0.8D);
        return level.noCollision(space) ? feet : null;
    }
}
