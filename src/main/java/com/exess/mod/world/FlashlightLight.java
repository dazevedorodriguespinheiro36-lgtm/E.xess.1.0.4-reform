package com.exess.mod.world;

import com.exess.mod.item.FlashlightItem;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Luz da lanterna: um bloco de luz invisivel (vanilla, funciona com shaders) colocado no ponto
 * para onde o jogador esta olhando. A intensidade sobe e desce aos poucos (1 nivel por tick).
 */
public class FlashlightLight {
    private static class State {
        ResourceKey<Level> dim;
        BlockPos pos;
        int level;
        int placedLevel = -1;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    /** 0 = desligada, 1 = 100%, 2 = 65%, 3 = 30%. */
    private static int stage(ServerPlayer p) {
        for (ItemStack s : new ItemStack[]{p.getMainHandItem(), p.getOffhandItem()}) {
            if (s.getItem() instanceof FlashlightItem && s.hasTag()) {
                return s.getTag().getInt("Stage");
            }
        }
        return 0;
    }

    private static String key(ResourceKey<Level> dim, BlockPos pos) {
        return dim.location() + "|" + pos.asLong();
    }

    public static void tick(ServerLevel sl, ServerPlayer p, ExessData data) {
        UUID id = p.getUUID();
        int stage = stage(p);
        int target = stage == 1 ? 15 : stage == 2 ? 10 : stage == 3 ? 5 : 0;
        double range = stage == 1 ? 15.0D : stage == 2 ? 11.0D : 6.0D;
        State st = STATES.get(id);
        if (st == null) {
            if (target == 0) {
                return;
            }
            st = new State();
            st.dim = sl.dimension();
            STATES.put(id, st);
        }
        if (st.dim != sl.dimension()) {
            remove(sl.getServer(), st, data);
            st.dim = sl.dimension();
        }
        if (st.level < target) {
            st.level++;
        } else if (st.level > target) {
            st.level--;
        }
        if (st.level <= 0 && target == 0) {
            remove(sl.getServer(), st, data);
            STATES.remove(id);
            return;
        }
        if ((sl.getGameTime() & 1L) != 0L && st.pos != null) {
            return;
        }
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        BlockHitResult hit = sl.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 point = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation().subtract(look.scale(0.6D));
        BlockPos want = BlockPos.containing(point);
        if (want.equals(st.pos) && st.placedLevel == st.level) {
            return;
        }
        remove(sl.getServer(), st, data);
        if (st.level > 0 && sl.hasChunkAt(want) && sl.getBlockState(want).isAir()) {
            sl.setBlock(want, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, st.level), 2);
            st.pos = want;
            st.placedLevel = st.level;
            data.lights.add(key(sl.dimension(), want));
            data.setDirty();
        }
    }

    private static void remove(MinecraftServer server, State st, ExessData data) {
        if (st.pos == null) {
            return;
        }
        ServerLevel l = server.getLevel(st.dim);
        if (l != null && l.getBlockState(st.pos).is(Blocks.LIGHT)) {
            l.setBlock(st.pos, Blocks.AIR.defaultBlockState(), 2);
        }
        data.lights.remove(key(st.dim, st.pos));
        data.setDirty();
        st.pos = null;
        st.placedLevel = -1;
    }

    public static void clear(MinecraftServer server, UUID id, ExessData data) {
        State st = STATES.remove(id);
        if (st != null) {
            remove(server, st, data);
        }
    }

    public static void clearAll(MinecraftServer server, ExessData data) {
        for (State st : STATES.values()) {
            remove(server, st, data);
        }
        STATES.clear();
    }

    /** Na inicializacao, apaga luzes que ficaram para tras se o jogo fechou de repente. */
    public static void cleanupLeftovers(MinecraftServer server, ExessData data) {
        for (String s : data.lights) {
            String[] parts = s.split("\\|");
            if (parts.length != 2) {
                continue;
            }
            ServerLevel l = server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(parts[0])));
            if (l == null) {
                continue;
            }
            BlockPos pos = BlockPos.of(Long.parseLong(parts[1]));
            if (l.getBlockState(pos).is(Blocks.LIGHT)) {
                l.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        data.lights.clear();
        data.setDirty();
    }
}
