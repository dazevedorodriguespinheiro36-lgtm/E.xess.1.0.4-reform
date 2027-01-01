package com.exess.mod.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractGlassBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class Spots {

    /** Lugar no chao entre min e max blocos de distancia do centro. Pode retornar null. */
    public static BlockPos around(ServerLevel level, Entity center, int min, int max, RandomSource r) {
        for (int i = 0; i < 8; i++) {
            double ang = r.nextDouble() * Math.PI * 2.0;
            double dist = min + r.nextDouble() * (max - min);
            int x = Mth.floor(center.getX() + Math.cos(ang) * dist);
            int z = Mth.floor(center.getZ() + Math.sin(ang) * dist);
            if (!level.hasChunkAt(new BlockPos(x, 64, z))) {
                continue;
            }
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            if (!level.getFluidState(top.below()).isEmpty()) {
                continue;
            }
            return top;
        }
        return null;
    }

    /** True se uma criatura com essa altura cabe em pe aqui (chao solido, ar em cima, sem agua). */
    public static boolean standable(Level level, int x, int y, int z, int height) {
        if (level.isOutsideBuildHeight(y) || !level.hasChunkAt(new BlockPos(x, y, z))) {
            return false;
        }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, y - 1, z);
        if (level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
            return false;
        }
        for (int h = 0; h < height; h++) {
            p.set(x, y + h, z);
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty() || !level.getFluidState(p).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** Procura a altura em que da para ficar em pe nessa coluna, perto de aroundY. Null se nao tem. */
    public static Integer findStandY(Level level, int x, int z, int aroundY, int height) {
        for (int i = 0; i <= 9; i++) {
            if (standable(level, x, aroundY + i, z, height)) {
                return aroundY + i;
            }
            if (i > 0 && standable(level, x, aroundY - i, z, height)) {
                return aroundY - i;
            }
        }
        return null;
    }

    /** Um lugar de caverna (embaixo da terra) perto do centro. Pode retornar null. */
    public static BlockPos cave(ServerLevel level, Entity center, int min, int max, RandomSource r, int height) {
        for (int i = 0; i < 80; i++) {
            int x = Mth.floor(center.getX() + (r.nextDouble() * 2.0 - 1.0) * max);
            int z = Mth.floor(center.getZ() + (r.nextDouble() * 2.0 - 1.0) * max);
            int y = Mth.floor(center.getY()) - 25 + r.nextInt(35);
            double dx = x - center.getX();
            double dz = z - center.getZ();
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d < min || d > max) {
                continue;
            }
            if (!standable(level, x, y, z, height)) {
                continue;
            }
            BlockPos pos = new BlockPos(x, y, z);
            if (level.canSeeSky(pos)) {
                continue;
            }
            if (y > level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 4) {
                continue;
            }
            return pos;
        }
        return null;
    }

    /** Um lugar escondido atras de uma arvore (do ponto de vista do jogador). Pode retornar null. */
    public static BlockPos behindTree(ServerLevel level, Entity player, RandomSource r) {
        for (int i = 0; i < 40; i++) {
            double ang = r.nextDouble() * Math.PI * 2.0;
            double dist = 16.0 + r.nextDouble() * 20.0;
            int x = Mth.floor(player.getX() + Math.cos(ang) * dist);
            int z = Mth.floor(player.getZ() + Math.sin(ang) * dist);
            if (!level.hasChunkAt(new BlockPos(x, 64, z))) {
                continue;
            }
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            BlockPos trunk = top.below();
            if (!level.getBlockState(trunk).is(BlockTags.LOGS)) {
                continue;
            }
            BlockPos base = trunk;
            for (int k = 0; k < 40 && level.getBlockState(base.below()).is(BlockTags.LOGS); k++) {
                base = base.below();
            }
            double ax = x - player.getX();
            double az = z - player.getZ();
            double len = Math.sqrt(ax * ax + az * az);
            if (len < 1.0) {
                continue;
            }
            int cx = x + (int) Math.round(ax / len * 1.6);
            int cz = z + (int) Math.round(az / len * 1.6);
            Integer y = findStandY(level, cx, cz, base.getY(), 2);
            if (y != null) {
                return new BlockPos(cx, y, cz);
            }
        }
        return null;
    }

    /** Um lugar fora da linha de visao do jogador (atras de morro, arvore, construcao). */
    public static BlockPos hidden(ServerLevel level, Player p, int min, int max, RandomSource r) {
        Vec3 eye = p.getEyePosition();
        BlockPos fallback = null;
        for (int i = 0; i < 14; i++) {
            BlockPos pos = around(level, p, min, max, r);
            if (pos == null) {
                continue;
            }
            if (fallback == null) {
                fallback = pos;
            }
            Vec3 target = Vec3.atCenterOf(pos).add(0.0, 1.5, 0.0);
            BlockHitResult hit = level.clip(new ClipContext(eye, target, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, p));
            if (hit.getType() != HitResult.Type.MISS) {
                return pos;
            }
        }
        return fallback;
    }

    private static boolean solid(Level level, BlockPos pos) {
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    /** True se o jogador parece estar dentro de uma construcao (teto em cima e paredes em volta). */
    public static boolean isIndoors(ServerLevel level, Entity p) {
        BlockPos head = p.blockPosition().above();
        boolean roof = false;
        for (int h = 1; h <= 8; h++) {
            if (solid(level, head.above(h))) {
                roof = true;
                break;
            }
        }
        if (!roof) {
            return false;
        }
        int walls = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            for (int k = 1; k <= 8; k++) {
                if (solid(level, head.relative(d, k))) {
                    walls++;
                    break;
                }
            }
        }
        return walls >= 3;
    }

    /**
     * Lugar do lado de FORA de uma janela (vidro ou grade) da casa onde o jogador esta.
     * Retorna null se ele nao esta em casa ou nao ha janela.
     */
    public static BlockPos kingSpot(ServerLevel level, Entity p, RandomSource r) {
        if (!isIndoors(level, p)) {
            return null;
        }
        BlockPos c = p.blockPosition();
        for (int i = 0; i < 200; i++) {
            BlockPos w = c.offset(r.nextInt(17) - 8, r.nextInt(6) - 2, r.nextInt(17) - 8);
            if (!level.hasChunkAt(w)) {
                continue;
            }
            BlockState s = level.getBlockState(w);
            if (!(s.getBlock() instanceof AbstractGlassBlock) && !(s.getBlock() instanceof IronBarsBlock)) {
                continue;
            }
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos in = w.relative(d.getOpposite());
                BlockPos out = w.relative(d);
                if (!level.isEmptyBlock(in) || !level.isEmptyBlock(out)) {
                    continue;
                }
                if (level.canSeeSky(in) || !level.canSeeSky(out)) {
                    continue;
                }
                BlockPos far = w.relative(d, 4);
                Integer y = findStandY(level, far.getX(), far.getZ(), w.getY(), 3);
                if (y == null) {
                    continue;
                }
                BlockPos spot = new BlockPos(far.getX(), y, far.getZ());
                if (level.canSeeSky(spot)) {
                    return spot;
                }
            }
        }
        return null;
    }

    /** Lugar 8 a 16 blocos na frente da porta de uma casa perto do jogador (do lado de fora). */
    public static BlockPos entrance(ServerLevel level, Entity p, RandomSource r) {
        BlockPos c = p.blockPosition();
        for (int i = 0; i < 200; i++) {
            BlockPos d = c.offset(r.nextInt(41) - 20, r.nextInt(13) - 6, r.nextInt(41) - 20);
            if (!level.hasChunkAt(d)) {
                continue;
            }
            BlockState s = level.getBlockState(d);
            if (!s.is(net.minecraft.tags.BlockTags.DOORS) || s.getValue(DoorBlock.HALF) != DoubleBlockHalf.LOWER) {
                continue;
            }
            Direction f = s.getValue(DoorBlock.FACING);
            for (Direction dir : new Direction[]{f, f.getOpposite()}) {
                BlockPos cell = d.relative(dir);
                if (!level.isEmptyBlock(cell) || !level.canSeeSky(cell)) {
                    continue;
                }
                for (int t = 0; t < 6; t++) {
                    int k = 8 + r.nextInt(9);
                    BlockPos far = d.relative(dir, k);
                    Integer y = findStandY(level, far.getX(), far.getZ(), d.getY(), 2);
                    if (y != null && level.canSeeSky(new BlockPos(far.getX(), y, far.getZ()))) {
                        return new BlockPos(far.getX(), y, far.getZ());
                    }
                }
            }
        }
        return null;
    }

    /**
     * Ponto para o Levy Evil: 25 a 45 blocos, nunca na frente do jogador, de preferencia escondido,
     * em lugar escuro e longe do ultimo ponto onde ele apareceu (last pode ser null).
     */
    public static BlockPos levySpot(ServerLevel level, Player p, RandomSource r, BlockPos last) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        BlockPos fallback = null;
        for (int i = 0; i < 24; i++) {
            BlockPos pos = around(level, p, 25, 45, r);
            if (pos == null || level.getMaxLocalRawBrightness(pos) > 9) {
                continue;
            }
            if (last != null && last.distSqr(pos) < 30.0D * 30.0D) {
                continue;
            }
            Vec3 to = new Vec3(pos.getX() + 0.5D - p.getX(), 0.0D, pos.getZ() + 0.5D - p.getZ()).normalize();
            boolean front = look.x * to.x + look.z * to.z > 0.5D;
            Vec3 target = Vec3.atCenterOf(pos).add(0.0, 1.5, 0.0);
            BlockHitResult hit = level.clip(new ClipContext(eye, target, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, p));
            boolean hidden = hit.getType() != HitResult.Type.MISS;
            if (hidden && !front) {
                return pos;
            }
            if (!front && fallback == null) {
                fallback = pos;
            }
        }
        return fallback;
    }
}
