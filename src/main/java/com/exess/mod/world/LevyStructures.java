package com.exess.mod.world;

import com.exess.mod.Balance;
import java.util.Random;
import java.util.Set;
import com.exess.mod.world.WorldChangeEvent.Cause;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Estruturas da dimensao Levy Evil (torres, colunas, monumentos e ruinas de xadrez).
 * Sao colocadas perto do jogador, uma vez por chunk, de forma deterministica (mesmo lugar sempre).
 */
public class LevyStructures {
    private static final Block[] STONES = {
            Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.POLISHED_BLACKSTONE_BRICKS,
            Blocks.BLACKSTONE, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.COBBLED_DEEPSLATE};

    private static long mix(int cx, int cz) {
        return cx * 341873128712L + cz * 132897987541L + 0x5DEECE66DL;
    }

    private static boolean starts(int cx, int cz) {
        return new Random(mix(cx, cz)).nextInt(Balance.LEVY_STRUCTURE_RARITY) == 0;
    }

    private static boolean loaded(ServerLevel sl, int cx, int cz) {
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                if (!sl.hasChunk(cx + i, cz + j)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Chame de tempos em tempos para cada jogador na dimensao. Constroi no maximo uma estrutura por chamada. */
    public static void tick(ServerLevel sl, ExessData data, ServerPlayer p) {
        ChunkPos cp = p.chunkPosition();
        int rad = Balance.LEVY_STRUCTURE_RADIUS;
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dz = -rad; dz <= rad; dz++) {
                int cx = cp.x + dx;
                int cz = cp.z + dz;
                if (!starts(cx, cz)) {
                    continue;
                }
                long key = ChunkPos.asLong(cx, cz);
                if (data.built.contains(key) || !loaded(sl, cx, cz)) {
                    continue;
                }
                build(sl, cx, cz);
                // Also remember rejected sites so they are not surveyed every second.
                data.built.add(key);
                data.setDirty();
                return;
            }
        }
    }

    // ---------------------------------------------------------------- construcao

    private static void put(ServerLevel sl, int x, int y, int z, BlockState s) {
        if (y > sl.getMinBuildHeight() && y < sl.getMaxBuildHeight() - 1) {
            BlockPos pos = new BlockPos(x, y, z);
            if (WorldSafety.allowChange(sl, pos, s, Cause.STRUCTURE, null)) sl.setBlock(pos, s, 2);
        }
    }

    private static BlockState stone(Random r) {
        return STONES[r.nextInt(STONES.length)].defaultBlockState();
    }

    private static void build(ServerLevel sl, int cx, int cz) {
        Random r = new Random(mix(cx, cz) ^ 0xA5A5A5L);
        int x = cx * 16 + 8;
        int z = cz * 16 + 8;
        int ground = sl.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        if (!sl.getFluidState(new BlockPos(x, ground - 1, z)).isEmpty()) {
            return;
        }
        int y0 = ground - 2; // parcialmente enterrada
        BlockPos min = new BlockPos(x - 11, y0, z - 11);
        BlockPos max = new BlockPos(x + 11, Math.min(sl.getMaxBuildHeight() - 1, ground + 36), z + 11);
        if (!WorldSafety.allowArea(sl, min, max, Cause.STRUCTURE, null)
                || !WorldSafety.naturalArea(sl, min, max, Set.of())) return;
        int roll = r.nextInt(100);
        if (roll < 30) {
            tower(sl, r, x, y0, z);
        } else if (roll < 60) {
            column(sl, r, x, y0, z);
        } else if (roll < 75) {
            pawnMonument(sl, r, x, y0, z);
        } else {
            ruin(sl, r, x, y0, z);
        }
    }

    /** Torre de xadrez (torre): casca oca com ameias, janelas e partes caidas. */
    private static void tower(ServerLevel sl, Random r, int x, int y0, int z) {
        int h = 14 + r.nextInt(13);
        int rad = 4;
        for (int y = 0; y < h; y++) {
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    boolean wall = Math.abs(dx) == rad || Math.abs(dz) == rad;
                    boolean floor = y % 8 == 0 && y > 0;
                    if (!wall && !floor) {
                        continue;
                    }
                    if (y > h * 0.55 && r.nextFloat() < (y - h * 0.55) / (h * 0.9)) {
                        continue; // parte destruida
                    }
                    if (wall && y >= 3 && y % 6 == 3 && (dx == 0 || dz == 0)) {
                        continue; // janela
                    }
                    if (wall && y < 3 && dz == rad && dx >= -1 && dx <= 1) {
                        continue; // entrada
                    }
                    put(sl, x + dx, y0 + y, z + dz, stone(r));
                }
            }
        }
        // ameias
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dz = -rad; dz <= rad; dz++) {
                if ((Math.abs(dx) == rad || Math.abs(dz) == rad) && ((dx + dz) & 1) == 0 && r.nextFloat() < 0.8F) {
                    put(sl, x + dx, y0 + h, z + dz, stone(r));
                }
            }
        }
        put(sl, x, y0 + 1, z, Blocks.REDSTONE_TORCH.defaultBlockState());
    }

    /** Coluna enorme com base e capitel, e uma luz vermelha no topo. */
    private static void column(ServerLevel sl, Random r, int x, int y0, int z) {
        int h = 12 + r.nextInt(23);
        int rad = r.nextBoolean() ? 1 : 2;
        for (int y = 0; y < h; y++) {
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    if (y > h * 0.7 && r.nextFloat() < 0.25F) {
                        continue;
                    }
                    put(sl, x + dx, y0 + y, z + dz, stone(r));
                }
            }
        }
        for (int dx = -rad - 1; dx <= rad + 1; dx++) {
            for (int dz = -rad - 1; dz <= rad + 1; dz++) {
                put(sl, x + dx, y0, z + dz, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                put(sl, x + dx, y0 + h, z + dz, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
            }
        }
        if (r.nextFloat() < 0.7F) {
            put(sl, x, y0 + h + 1, z, Blocks.REDSTONE_TORCH.defaultBlockState());
        }
    }

    /** Monumento gigante de peao (casca oca). */
    private static void pawnMonument(ServerLevel sl, Random r, int x, int y0, int z) {
        int[] radii = {7, 7, 6, 5, 3, 3, 3, 3, 3, 3, 3, 3, 3, 2, 2, 2, 2, 2, 2, 4, 4};
        for (int y = 0; y < radii.length; y++) {
            ring(sl, r, x, y0 + y, z, radii[y], y < 3);
        }
        int hy = y0 + radii.length + 3;
        for (int dy = -4; dy <= 4; dy++) {
            int rr = (int) Math.round(Math.sqrt(Math.max(0, 25 - dy * dy)));
            ring(sl, r, x, hy + dy, z, rr, false);
        }
        put(sl, x, hy + 5, z, Blocks.REDSTONE_TORCH.defaultBlockState());
    }

    private static void ring(ServerLevel sl, Random r, int x, int y, int z, int rad, boolean solid) {
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dz = -rad; dz <= rad; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= rad + 0.3D && (solid || d >= rad - 1.2D)) {
                    put(sl, x + dx, y, z + dz, stone(r));
                }
            }
        }
    }

    /** Castelo em ruinas: muralha quebrada com quatro torres nos cantos. */
    private static void ruin(ServerLevel sl, Random r, int x, int y0, int z) {
        int half = 9;
        int wallH = 6 + r.nextInt(4);
        for (int i = -half; i <= half; i++) {
            for (int y = 0; y < wallH; y++) {
                if (r.nextFloat() < 0.15F + y * 0.06F) {
                    continue;
                }
                put(sl, x + i, y0 + y, z - half, stone(r));
                if (y >= 4 || i < -1 || i > 1) put(sl, x + i, y0 + y, z + half, stone(r));
                put(sl, x - half, y0 + y, z + i, stone(r));
                put(sl, x + half, y0 + y, z + i, stone(r));
            }
        }
        int[][] corners = {{-half, -half}, {half, -half}, {-half, half}, {half, half}};
        for (int[] c : corners) {
            int th = 12 + r.nextInt(6);
            for (int y = 0; y < th; y++) {
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                        if (!edge || (y > th * 0.6 && r.nextFloat() < 0.35F)) {
                            continue;
                        }
                        put(sl, x + c[0] + dx, y0 + y, z + c[1] + dz, stone(r));
                    }
                }
            }
        }
        put(sl, x, y0 + 1, z, Blocks.REDSTONE_TORCH.defaultBlockState());
    }

    // ---------------------------------------------------------------- marcadores (eventos psicologicos)

    /** Pecinha de xadrez pequena (4 blocos de altura). */
    public static boolean marker(ServerLevel sl, BlockPos base) {
        BlockPos min = base.below();
        BlockPos max = base.above(3);
        if (!WorldSafety.allowArea(sl, min, max, Cause.MARKER, null)
                || !WorldSafety.naturalArea(sl, min, max, Set.of())) return false;
        BlockState[] states = {Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(),
                Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState(),
                Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState(), Blocks.POLISHED_BLACKSTONE.defaultBlockState()};
        for (int i = 0; i < states.length; i++) {
            if (!WorldSafety.allowChange(sl, base.above(i), states[i], Cause.MARKER, null)) return false;
        }
        for (int i = 0; i < states.length; i++) sl.setBlock(base.above(i), states[i], 2);
        return true;
    }

    public static boolean eraseMarker(ServerLevel sl, BlockPos base) {
        if (!WorldSafety.allowArea(sl, base, base.above(3), Cause.MARKER_REMOVE, null)) return false;
        for (int i = 0; i < 4; i++) {
            BlockPos p = base.above(i);
            BlockState s = sl.getBlockState(p);
            if (s.isAir()) continue;
            if (!WorldSafety.allowChange(sl, p, Blocks.AIR.defaultBlockState(), Cause.MARKER_REMOVE, null)) return false;
        }
        for (int i = 0; i < 4; i++) {
            BlockPos p = base.above(i);
            BlockState s = sl.getBlockState(p);
            if (s.is(Blocks.POLISHED_BLACKSTONE_BRICKS) || s.is(Blocks.POLISHED_BLACKSTONE_BRICK_WALL)
                    || s.is(Blocks.POLISHED_BLACKSTONE)) {
                sl.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        return true;
    }
}
