package com.exess.mod.world;

import java.util.Set;
import java.util.UUID;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BedBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;
import com.exess.mod.world.WorldChangeEvent.Cause;

/** Conservative checks shared by all destructive and constructive E.xess events. */
public final class WorldSafety {
    private WorldSafety() {}
    private static final GameProfile PROTECTION_PROFILE =
            new GameProfile(UUID.fromString("54c6dbcf-48b4-4d35-8fc9-c56d1e7a1040"), "[E.xess]");

    private static boolean vanilla(BlockState state) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        return id != null && "minecraft".equals(id.getNamespace());
    }

    /** Terrain that may be altered. Building blocks, mod blocks and block entities are excluded. */
    private static boolean terrain(BlockState s) {
        if (!vanilla(s) || s.hasBlockEntity()) return false;
        if (s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.DIRT) || s.is(BlockTags.SAND)) return true;
        if (s.is(Blocks.GRAVEL) || s.is(Blocks.CLAY) || s.is(Blocks.SNOW)
                || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.ICE) || s.is(Blocks.PACKED_ICE)) return true;
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(s.getBlock());
        return id != null && id.getPath().endsWith("_ore");
    }

    /** Used for surveys and placement tracking. Natural trees may be surveyed, but player trees are tracked. */
    public static boolean naturalForSurvey(BlockState s) {
        if (s.is(Blocks.AIR) || s.is(Blocks.CAVE_AIR) || s.is(Blocks.VOID_AIR)) return true;
        if (!vanilla(s) || s.hasBlockEntity()) return false;
        return terrain(s) || s.is(Blocks.BEDROCK) || s.is(Blocks.WATER) || s.is(Blocks.LAVA)
                || s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || s.canBeReplaced();
    }

    private static boolean valid(ServerLevel level, BlockPos pos) {
        return !level.isOutsideBuildHeight(pos) && level.hasChunkAt(pos)
                && level.getWorldBorder().isWithinBounds(pos);
    }

    // Protect the configured spawn square even for operator players.
    private static boolean spawnIntersects(ServerLevel level, BlockPos min, BlockPos max) {
        if (level.dimension() != Level.OVERWORLD) return false;
        int radius = level.getServer().getSpawnProtectionRadius();
        if (radius <= 0) return false;
        BlockPos spawn = level.getSharedSpawnPos();
        return (long) min.getX() <= (long) spawn.getX() + radius
                && (long) max.getX() >= (long) spawn.getX() - radius
                && (long) min.getZ() <= (long) spawn.getZ() + radius
                && (long) max.getZ() >= (long) spawn.getZ() - radius;
    }

    /** Check a proposed bulk operation and let claim mods veto its entire bounding box. */
    public static boolean allowArea(ServerLevel level, BlockPos min, BlockPos max, Cause cause,
                                    @Nullable LivingEntity actor) {
        if (level.isOutsideBuildHeight(min) || level.isOutsideBuildHeight(max)
                || !level.getWorldBorder().isWithinBounds(min) || !level.getWorldBorder().isWithinBounds(max)
                || spawnIntersects(level, min, max)) return false;
        return !MinecraftForge.EVENT_BUS.post(new WorldChangeEvent(level, min, max, cause, actor, null, true));
    }

    /** Check the entire region for existing construction. Only explicitly supplied bed halves may be ignored. */
    public static boolean naturalArea(ServerLevel level, BlockPos min, BlockPos max, Set<BlockPos> ignoredBeds) {
        return naturalArea(level, min, max, ignoredBeds, false);
    }

    private static boolean naturalArea(ServerLevel level, BlockPos min, BlockPos max,
                                       Set<BlockPos> ignoredBeds, boolean allowTrees) {
        PlacedBlocksData placed = PlacedBlocksData.get(level);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = min.getX(); x <= max.getX(); x++) {
            for (int z = min.getZ(); z <= max.getZ(); z++) {
                p.set(x, min.getY(), z);
                if (!valid(level, p)) return false;
                for (int y = min.getY(); y <= max.getY(); y++) {
                    p.setY(y);
                    BlockState s = level.getBlockState(p);
                    if (ignoredBeds.contains(p) && s.getBlock() instanceof BedBlock
                            && level.getBlockEntity(p) instanceof BedBlockEntity) continue;
                    // Existing timber buildings cannot reliably be distinguished from trees.
                    if (!allowTrees && s.is(BlockTags.LOGS)) return false;
                    if (placed.contains(p) || !naturalForSurvey(s)
                            || (!s.isAir() && level.getBlockEntity(p) != null)) return false;
                }
            }
        }
        return true;
    }

    /** Check each actual write, including air replacement and Forge's entity destruction hook. */
    public static boolean allowChange(ServerLevel level, BlockPos pos, BlockState replacement,
                                      Cause cause, @Nullable LivingEntity actor) {
        pos = pos.immutable();
        if (!valid(level, pos) || spawnIntersects(level, pos, pos)) return false;
        BlockState old = level.getBlockState(pos);
        if (old == replacement || !vanilla(old)) return false;
        boolean isolatedBed = cause == Cause.BED && vanilla(old) && old.getBlock() instanceof BedBlock
                && level.getBlockEntity(pos) instanceof BedBlockEntity;
        if (!isolatedBed) {
            if (old.hasBlockEntity() || level.getBlockEntity(pos) != null || PlacedBlocksData.get(level).contains(pos)) return false;
            boolean marker = cause == Cause.MARKER_REMOVE && (old.is(Blocks.POLISHED_BLACKSTONE_BRICKS)
                    || old.is(Blocks.POLISHED_BLACKSTONE_BRICK_WALL) || old.is(Blocks.POLISHED_BLACKSTONE));
            if (!old.isAir() && !terrain(old) && !marker) {
                boolean tree = cause == Cause.QUEEN && vanilla(old)
                        && (old.is(BlockTags.LOGS) || old.is(BlockTags.LEAVES));
                if (!tree || !naturalTreePart(level, pos, old)) return false;
            }
            if ((cause == Cause.PIECE || cause == Cause.QUEEN) && terrain(old)
                    && !naturalArea(level, pos.offset(-2, -2, -2), pos.offset(2, 2, 2), Set.of())) return false;
        }
        if (!old.isAir()) {
            if (!old.getFluidState().isEmpty() || old.getDestroySpeed(level, pos) < 0.0F) return false;
            if (actor != null && !ForgeHooks.canEntityDestroy(level, pos, actor)) return false;
        }
        if (MinecraftForge.EVENT_BUS.post(new WorldChangeEvent(level, pos, pos, cause, actor, replacement, false))) return false;
        // Claim mods commonly listen to BreakEvent. Use a dedicated, non-operator fake
        // player as a conservative permission probe, including for placements in air.
        // This only posts the event. It does not perform a player break or drop items.
        FakePlayer probe = FakePlayerFactory.get(level, PROTECTION_PROFILE);
        probe.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        return !MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, old, probe));
    }

    private static boolean naturalTreePart(ServerLevel level, BlockPos pos, BlockState state) {
        BlockPos min = pos.offset(-2, -1, -2);
        BlockPos max = pos.offset(2, 8, 2);
        if (!naturalArea(level, min, max, Set.of(), true)) return false;
        if (state.is(BlockTags.LEAVES)) return true;
        // Avoid treating isolated logs or timber walls as trees.
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, 0, -2), max)) {
            if (level.getBlockState(p).is(BlockTags.LEAVES)) return true;
        }
        return false;
    }
}
