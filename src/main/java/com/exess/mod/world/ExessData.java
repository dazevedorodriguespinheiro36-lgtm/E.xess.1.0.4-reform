package com.exess.mod.world;

import com.exess.mod.Balance;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Guarda no mundo o progresso do terror (salvo junto com o save). */
public class ExessData extends SavedData {
    /** Momento (gameTime) em que a Rainha (iniciada pelo Peao) deve aparecer; -1 = nenhum evento marcado. */
    public long queenAt = -1L;
    public UUID queenTarget = null;
    public boolean catForce = false;
    private final Map<String, Long> timers = new HashMap<>();
    /** Luzes da lanterna ainda colocadas (para limpar se o jogo fechar de repente): "dimensao|pos". */
    public final Set<String> lights = new HashSet<>();
    /** Chunks da dimensao Levy Evil que ja receberam estrutura. */
    public final Set<Long> built = new HashSet<>();

    public static ExessData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage()
                .computeIfAbsent(ExessData::load, ExessData::new, "exess_data");
    }

    public long timer(String key, long def) {
        return timers.getOrDefault(key, def);
    }

    public void setTimer(String key, long value) {
        timers.put(key, value);
        setDirty();
    }

    /** Fase final do Gato: depois do dia 20 (ou ligada pelo comando). */
    public boolean catActive(ServerLevel level) {
        return catForce || level.getServer().overworld().getDayTime() >= Balance.CAT_ACTIVE_DAY * 24000L;
    }

    public static ExessData load(CompoundTag tag) {
        ExessData d = new ExessData();
        d.queenAt = tag.contains("queenAt") ? tag.getLong("queenAt") : -1L;
        if (tag.hasUUID("queenTarget")) {
            d.queenTarget = tag.getUUID("queenTarget");
        }
        d.catForce = tag.getBoolean("catForce");
        CompoundTag t = tag.getCompound("timers");
        for (String k : t.getAllKeys()) {
            d.timers.put(k, t.getLong(k));
        }
        ListTag l = tag.getList("lights", Tag.TAG_STRING);
        for (int i = 0; i < l.size(); i++) {
            d.lights.add(l.getString(i));
        }
        for (long v : tag.getLongArray("built")) {
            d.built.add(v);
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLong("queenAt", queenAt);
        if (queenTarget != null) {
            tag.putUUID("queenTarget", queenTarget);
        }
        tag.putBoolean("catForce", catForce);
        CompoundTag t = new CompoundTag();
        for (Map.Entry<String, Long> e : timers.entrySet()) {
            t.putLong(e.getKey(), e.getValue());
        }
        tag.put("timers", t);
        ListTag l = new ListTag();
        for (String s : lights) {
            l.add(StringTag.valueOf(s));
        }
        tag.put("lights", l);
        long[] arr = new long[built.size()];
        int i = 0;
        for (long v : built) {
            arr[i++] = v;
        }
        tag.putLongArray("built", arr);
        return tag;
    }
}
