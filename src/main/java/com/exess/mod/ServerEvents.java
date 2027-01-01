package com.exess.mod;

import com.exess.mod.entity.BishopEntity;
import com.exess.mod.entity.KingEntity;
import com.exess.mod.entity.KnightEntity;
import com.exess.mod.entity.LevyEvilEntity;
import com.exess.mod.entity.MittensEntity;
import com.exess.mod.entity.NightmareMittensEntity;
import com.exess.mod.entity.PawnEntity;
import com.exess.mod.entity.QueenEntity;
import com.exess.mod.entity.RookEntity;
import com.exess.mod.entity.WhiteQueenEntity;
import com.exess.mod.util.Spots;
import com.exess.mod.world.ExessData;
import com.exess.mod.world.FlashlightLight;
import com.exess.mod.world.HoleTask;
import com.exess.mod.world.Levy;
import com.exess.mod.world.LevyStructures;
import com.exess.mod.world.PlacedBlocksData;
import com.exess.mod.world.WorldSafety;
import com.exess.mod.world.WorldChangeEvent.Cause;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = ExessMod.MODID)
public class ServerEvents {
    private static final Map<UUID, Long> JOINED = new HashMap<>();
    private static final Map<UUID, Long> LAST_DIG = new HashMap<>();
    /** A mensagem "Mittens entrou no jogo" sai UMA vez por sessao (nao uma por jogador). */
    private static boolean mittensActive = false;

    private static long silenceUntil = -1L;
    private static long silencePieceAt = -1L;
    private static int lastPieceSound = -1;
    private static final String[] PIECE_SOUNDS = {
            "minecraft:block.wood.step", "minecraft:block.wood.hit", "minecraft:block.wood.place"};
    private static final String[] RUMBLES = {
            "minecraft:ambient.cave", "minecraft:ambient.basalt_deltas.mood", "minecraft:ambient.soul_sand_valley.mood"};

    // dimensao Levy Evil (por jogador)
    private static final Map<UUID, Long> LEVY_ENTER = new HashMap<>();
    private static final Map<UUID, Long> LEVY_NEXT = new HashMap<>();
    private static final Map<UUID, BlockPos> LEVY_LAST = new HashMap<>();
    private static final Map<UUID, List<BlockPos>> LEVY_MARKERS = new HashMap<>();

    /** True enquanto o evento de silencio esta rolando. */
    public static boolean silent(ServerLevel sl) {
        return sl.getGameTime() < silenceUntil;
    }

    // ------------------------------------------------------------ entrada / saida / servidor

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            JOINED.put(sp.getUUID(), sp.serverLevel().getServer().overworld().getGameTime());
            LAST_DIG.remove(sp.getUUID());

            // Cada jogador recebe os proprios itens na primeira vez que entra neste mundo.
            ExessData data = ExessData.get(sp.serverLevel());
            String id = sp.getUUID().toString();
            if (data.timer("kit_" + id, 0L) == 0L) {
                data.setTimer("kit_" + id, 1L);
                giveIfMissing(sp, ModItems.RADAR.get());
                giveIfMissing(sp, ModItems.POCKET_WATCH.get());
            }
            if (data.timer("kit2_" + id, 0L) == 0L) {
                data.setTimer("kit2_" + id, 1L);
                giveIfMissing(sp, ModItems.FLASHLIGHT.get());
            }
            if (Balance.SHOW_LOAD_MESSAGE) {
                sp.displayClientMessage(Component.literal("E.xess 1.0.4 ativo").withStyle(ChatFormatting.DARK_GRAY), false);
            }
        }
    }

    /** Depois de morrer e renascer, recebe de novo o que estiver faltando. */
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            giveIfMissing(sp, ModItems.RADAR.get());
            giveIfMissing(sp, ModItems.POCKET_WATCH.get());
            giveIfMissing(sp, ModItems.FLASHLIGHT.get());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        JOINED.remove(id);
        LAST_DIG.remove(id);
        LEVY_ENTER.remove(id);
        LEVY_NEXT.remove(id);
        if (event.getEntity() instanceof ServerPlayer sp) {
            FlashlightLight.clear(sp.server, id, ExessData.get(sp.serverLevel()));
        }
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        FlashlightLight.cleanupLeftovers(event.getServer(), ExessData.get(event.getServer().overworld()));
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        FlashlightLight.clearAll(event.getServer(), ExessData.get(event.getServer().overworld()));
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        HoleTask.clear();
        JOINED.clear();
        LAST_DIG.clear();
        LEVY_ENTER.clear();
        LEVY_NEXT.clear();
        LEVY_LAST.clear();
        LEVY_MARKERS.clear();
        mittensActive = false;
        silenceUntil = -1L;
        silencePieceAt = -1L;
    }

    private static void giveIfMissing(ServerPlayer p, Item item) {
        for (ItemStack s : p.getInventory().items) {
            if (s.is(item)) {
                return;
            }
        }
        for (ItemStack s : p.getInventory().offhand) {
            if (s.is(item)) {
                return;
            }
        }
        ItemStack stack = new ItemStack(item);
        if (!p.getInventory().add(stack)) {
            p.drop(stack, false);
        }
    }

    // ------------------------------------------------------------ cavar (a Mittens pode perseguir)

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void trackPlacement(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer) || !(event.getLevel() instanceof ServerLevel sl)) return;
        if (event instanceof BlockEvent.EntityMultiPlaceEvent multi) {
            for (BlockSnapshot snapshot : multi.getReplacedBlockSnapshots()) trackPlaced(sl, snapshot.getPos());
        } else {
            trackPlaced(sl, event.getPos());
        }
    }

    private static void trackPlaced(ServerLevel sl, BlockPos pos) {
        BlockState state = sl.getBlockState(pos);
        if (!state.isAir()) PlacedBlocksData.get(sl).add(pos);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void untrackBroken(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof FakePlayer) && event.getLevel() instanceof ServerLevel sl) {
            PlacedBlocksData.get(sl).remove(event.getPos());
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer sp)) {
            return;
        }
        ServerLevel sl = sp.serverLevel();
        if (!sl.canSeeSky(sp.blockPosition())) {
            LAST_DIG.put(sp.getUUID(), sl.getGameTime());
        }
    }

    // ------------------------------------------------------------ loop principal

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.level.isClientSide || !(event.level instanceof ServerLevel sl)) {
            return;
        }
        ExessData data = ExessData.get(sl);
        for (ServerPlayer p : sl.players()) {
            FlashlightLight.tick(sl, p, data);
        }
        long now = sl.getGameTime();
        if (sl.dimension() == Level.OVERWORLD) {
            overworldTick(sl, data, now);
        } else if (sl.dimension() == Levy.LEVY) {
            levyTick(sl, data, now);
        }
    }

    private static <T extends Entity> boolean exists(ServerLevel sl, Class<T> cls) {
        return !sl.getEntities(EntityTypeTest.forClass(cls), e -> true).isEmpty();
    }

    private static <T extends Entity> int count(ServerLevel sl, Class<T> cls) {
        return sl.getEntities(EntityTypeTest.forClass(cls), e -> true).size();
    }

    /** Alguma peca perigosa em campo? (Peao, Mittens e as silhuetas nao contam.) */
    private static boolean pieceActive(ServerLevel sl) {
        return exists(sl, QueenEntity.class) || exists(sl, RookEntity.class) || exists(sl, BishopEntity.class)
                || exists(sl, KnightEntity.class) || exists(sl, KingEntity.class) || exists(sl, WhiteQueenEntity.class);
    }

    // ============================================================ OVERWORLD

    private static void overworldTick(ServerLevel sl, ExessData data, long now) {
        HoleTask.tick(sl);
        if (silencePieceAt >= 0L && now >= silencePieceAt) {
            silencePieceAt = -1L;
            for (ServerPlayer p : sl.players()) {
                if (!p.isSpectator()) {
                    pieceSound(sl, p, sl.random, "minecraft:block.wood.place");
                }
            }
        }
        if (now % Balance.CHECK_INTERVAL != 0) {
            return;
        }
        List<ServerPlayer> players = sl.players().stream().filter(p -> !p.isSpectator()).toList();
        if (players.isEmpty()) {
            return;
        }
        RandomSource r = sl.random;
        long dayTime = sl.getDayTime();
        long day = dayTime / 24000L;
        boolean night = (dayTime % 24000L) >= 13000L;
        ServerPlayer rnd = players.get(r.nextInt(players.size()));
        for (ServerPlayer p : players) {
            LEVY_ENTER.remove(p.getUUID());
            LEVY_NEXT.remove(p.getUUID());
        }

        mittensJoin(sl, players, now);
        mittensEvent(sl, data, players, now, day, r);

        // Peao: mensageiro, raro, de dia ou de noite
        if (r.nextFloat() < Balance.PAWN_CHANCE && data.queenAt < 0L && data.timer("king_pending", 0L) == 0L
                && !exists(sl, PawnEntity.class)) {
            BlockPos pos = Spots.around(sl, rnd, 18, 26, r);
            if (pos != null && ModEntities.PAWN.get().spawn(sl, pos, MobSpawnType.EVENT) != null
                    && data.timer("pawn_seen", 0L) == 0L) {
                data.setTimer("pawn_seen", 1L);
                data.setTimer("pawn_first_day", day);
            }
        }

        if (night) {
            boolean active = pieceActive(sl);

            // o que o Peao decidiu
            if (!active && data.queenAt >= 0L && now >= data.queenAt) {
                if (spawnQueen(sl, data, players, rnd, r, true)) {
                    data.queenAt = -1L;
                    data.setDirty();
                    setNext(data, "queen", day, Balance.QUEEN_GAP_MIN, Balance.QUEEN_GAP_MAX, r);
                    registerAppearance(data, now, dayTime);
                    active = true;
                }
            }
            if (!active && data.timer("king_pending", 0L) == 1L) {
                if (spawnKing(sl, rnd, r)) {
                    data.setTimer("king_pending", 0L);
                    setNext(data, "king", day, Balance.KING_GAP_MIN, Balance.KING_GAP_MAX, r);
                    registerAppearance(data, now, dayTime);
                    active = true;
                }
            }
            // aparicoes naturais, com os limites globais
            if (!active && canSpawnPiece(data, now, dayTime)) {
                trySpawnNatural(sl, data, players, rnd, now, dayTime, day, r);
            }

            // Mittens Nightmare: so observa
            if (now >= data.timer("nightmare_cool", 0L) && r.nextFloat() < Balance.NIGHTMARE_CAT_CHANCE
                    && !exists(sl, NightmareMittensEntity.class)) {
                BlockPos pos = Spots.around(sl, rnd, 20, 35, r);
                if (pos != null) {
                    ModEntities.NIGHTMARE.get().spawn(sl, pos, MobSpawnType.EVENT);
                    data.setTimer("nightmare_cool", now + Balance.NIGHTMARE_CAT_COOLDOWN);
                }
            }
        }

        scareEvents(sl, data, players, rnd, now, day, night, r);

        if (data.catActive(sl)) {
            for (ServerPlayer p : players) {
                if (r.nextFloat() < Balance.CAT_EVENT_CHANCE) {
                    catEvent(sl, p, r);
                }
            }
        }
    }

    // ---------------- controle global de spawn

    private static boolean canSpawnPiece(ExessData data, long now, long dayTime) {
        if (now - data.timer("last_piece", -1000000L) < Balance.MIN_GAP_TICKS) {
            return false;
        }
        long idx = dayTime / 24000L;
        return data.timer("night_idx", -1L) != idx || data.timer("night_count", 0L) < Balance.MAX_PIECES_PER_NIGHT;
    }

    private static void registerAppearance(ExessData data, long now, long dayTime) {
        long idx = dayTime / 24000L;
        if (data.timer("night_idx", -1L) != idx) {
            data.setTimer("night_idx", idx);
            data.setTimer("night_count", 0L);
        }
        data.setTimer("night_count", data.timer("night_count", 0L) + 1L);
        data.setTimer("last_piece", now);
    }

    private static void setNext(ExessData data, String name, long day, int min, int max, RandomSource r) {
        data.setTimer("next_day_" + name, day + min + r.nextInt(max - min + 1));
    }

    private static boolean eligible(ExessData data, String name, long day) {
        int first = switch (name) {
            case "knight" -> Balance.KNIGHT_DAY;
            case "king" -> Balance.KING_DAY;
            case "bishop" -> Balance.BISHOP_DAY;
            case "rook" -> Balance.ROOK_DAY;
            case "white_queen" -> Balance.WQ_DAY;
            // Rainha Preta: so depois da primeira aparicao do Peao (+2 dias)
            default -> data.timer("pawn_seen", 0L) == 1L
                    ? (int) data.timer("pawn_first_day", 0L) + Balance.QUEEN_AFTER_PAWN_DAYS
                    : Integer.MAX_VALUE;
        };
        return day >= first && day >= data.timer("next_day_" + name, 0L);
    }

    private static void trySpawnNatural(ServerLevel sl, ExessData data, List<ServerPlayer> players, ServerPlayer rnd,
                                        long now, long dayTime, long day, RandomSource r) {
        List<String> names = new ArrayList<>(List.of("knight", "king", "bishop", "rook", "white_queen", "queen"));
        Collections.shuffle(names, new java.util.Random(r.nextLong()));
        for (String name : names) {
            if (!eligible(data, name, day) || r.nextFloat() >= Balance.PIECE_CHANCE) {
                continue;
            }
            boolean ok = false;
            int min = 1;
            int max = 1;
            switch (name) {
                case "knight" -> {
                    ok = spawnAround(sl, rnd, r, ModEntities.KNIGHT.get(), Balance.KNIGHT_DIST_MIN, Balance.KNIGHT_DIST_MAX);
                    min = Balance.KNIGHT_GAP_MIN;
                    max = Balance.KNIGHT_GAP_MAX;
                }
                case "king" -> {
                    ok = spawnKing(sl, rnd, r);
                    min = Balance.KING_GAP_MIN;
                    max = Balance.KING_GAP_MAX;
                }
                case "bishop" -> {
                    BlockPos pos = Spots.hidden(sl, rnd, Balance.BISHOP_DIST_MIN, Balance.BISHOP_DIST_MAX, r);
                    ok = pos != null && ModEntities.BISHOP.get().spawn(sl, pos, MobSpawnType.EVENT) != null;
                    min = Balance.BISHOP_GAP_MIN;
                    max = Balance.BISHOP_GAP_MAX;
                }
                case "rook" -> {
                    BlockPos pos = Spots.cave(sl, rnd, Balance.ROOK_DIST_MIN, Balance.ROOK_DIST_MAX, r, 3);
                    if (pos == null) {
                        pos = Spots.around(sl, rnd, Balance.ROOK_DIST_MIN, Balance.ROOK_DIST_MAX, r);
                    }
                    ok = pos != null && ModEntities.ROOK.get().spawn(sl, pos, MobSpawnType.EVENT) != null;
                    min = Balance.ROOK_GAP_MIN;
                    max = Balance.ROOK_GAP_MAX;
                }
                case "white_queen" -> {
                    ok = spawnAround(sl, rnd, r, ModEntities.WHITE_QUEEN.get(), Balance.WQ_DIST_MIN, Balance.WQ_DIST_MAX);
                    min = Balance.WQ_GAP_MIN;
                    max = Balance.WQ_GAP_MAX;
                }
                default -> {
                    ok = spawnQueen(sl, data, players, rnd, r, false);
                    min = Balance.QUEEN_GAP_MIN;
                    max = Balance.QUEEN_GAP_MAX;
                }
            }
            if (ok) {
                setNext(data, name, day, min, max, r);
                registerAppearance(data, now, dayTime);
                return;
            }
        }
    }

    private static boolean spawnAround(ServerLevel sl, ServerPlayer p, RandomSource r, EntityType<? extends Mob> type,
                                       int min, int max) {
        BlockPos pos = Spots.around(sl, p, min, max, r);
        return pos != null && type.spawn(sl, pos, MobSpawnType.EVENT) != null;
    }

    /** Rainha Preta. Se veio do Peao: cegueira de 5 s e UM som de caverna avisando que ela nasceu. */
    private static boolean spawnQueen(ServerLevel sl, ExessData data, List<ServerPlayer> players, ServerPlayer rnd,
                                      RandomSource r, boolean fromPawn) {
        ServerPlayer target = rnd;
        for (ServerPlayer p : players) {
            if (p.getUUID().equals(data.queenTarget)) {
                target = p;
            }
        }
        BlockPos pos = Spots.around(sl, target, 20, 28, r);
        if (pos == null || ModEntities.QUEEN.get().spawn(sl, pos, MobSpawnType.EVENT) == null) {
            return false;
        }
        if (fromPawn) {
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0, false, false));
            SoundEvent cave = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("minecraft:ambient.cave"));
            if (cave != null) {
                target.playNotifySound(cave, SoundSource.AMBIENT, 1.0F, 0.7F);
            }
        }
        return true;
    }

    /** Rei: do lado de fora da janela se o jogador esta em casa; senao, longe (20 a 35 blocos). */
    private static boolean spawnKing(ServerLevel sl, ServerPlayer p, RandomSource r) {
        BlockPos pos = Spots.kingSpot(sl, p, r);
        boolean far = false;
        if (pos == null) {
            pos = Spots.around(sl, p, Balance.KING_DIST_MIN, Balance.KING_DIST_MAX, r);
            far = true;
        }
        if (pos == null) {
            return false;
        }
        KingEntity k = ModEntities.KING.get().spawn(sl, pos, MobSpawnType.EVENT);
        if (k == null) {
            return false;
        }
        k.setFar(far);
        return true;
    }

    // ---------------- sustos de som

    private static void scareEvents(ServerLevel sl, ExessData data, List<ServerPlayer> players, ServerPlayer rnd,
                                    long now, long day, boolean night, RandomSource r) {
        boolean silent = silent(sl);
        if (!silent && now >= data.timer("silence_cool", 0L) && r.nextFloat() < Balance.SILENCE_CHANCE) {
            silenceUntil = now + Balance.SILENCE_TICKS;
            silencePieceAt = now + Balance.SILENCE_PIECE_AFTER;
            data.setTimer("silence_cool", now + Balance.SILENCE_COOLDOWN);
            for (ServerPlayer p : players) {
                p.addEffect(new MobEffectInstance(ModEffects.SILENCE.get(), Balance.SILENCE_TICKS, 0, false, false, false));
            }
            return;
        }
        if (silent || !night) {
            return;
        }
        long slot = day / Balance.CAVE_SOUND_EVERY_DAYS;
        if (slot >= 1L && slot > data.timer("cave_slot", 0L) && r.nextFloat() < Balance.CAVE_SOUND_CHANCE) {
            data.setTimer("cave_slot", slot);
            SoundEvent cave = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("minecraft:ambient.cave"));
            if (cave != null) {
                for (ServerPlayer p : players) {
                    p.playNotifySound(cave, SoundSource.AMBIENT, 1.0F, 0.6F + r.nextFloat() * 0.3F);
                }
            }
        }
        if (r.nextFloat() < Balance.PIECE_SOUND_CHANCE) {
            pieceSound(sl, rnd, r, nextPieceSound(r));
        }
        if (now >= data.timer("door_cool", 0L) && r.nextFloat() < Balance.DOOR_CHANCE && openDoor(sl, rnd, r)) {
            data.setTimer("door_cool", now + Balance.DOOR_COOLDOWN);
        }
    }

    private static String nextPieceSound(RandomSource r) {
        int idx;
        do {
            idx = r.nextInt(PIECE_SOUNDS.length);
        } while (idx == lastPieceSound);
        lastPieceSound = idx;
        return PIECE_SOUNDS[idx];
    }

    private static void pieceSound(ServerLevel sl, ServerPlayer p, RandomSource r, String id) {
        pieceSound(sl, p, r, id, 8, 20);
    }

    /** Toca o som entre min e max blocos do jogador, fora da frente dele. Sem particulas nem entidades. */
    private static void pieceSound(ServerLevel sl, ServerPlayer p, RandomSource r, String id, int min, int max) {
        SoundEvent s = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(id));
        if (s == null) {
            return;
        }
        Vec3 look = p.getLookAngle();
        for (int i = 0; i < 12; i++) {
            double ang = r.nextDouble() * Math.PI * 2.0;
            double dist = min + r.nextDouble() * (max - min);
            double dx = Math.cos(ang);
            double dz = Math.sin(ang);
            if (look.x * dx + look.z * dz > 0.3D) {
                continue;
            }
            sl.playSound(null, p.getX() + dx * dist, p.getY(), p.getZ() + dz * dist, s,
                    SoundSource.BLOCKS, 1.0F, 0.75F + r.nextFloat() * 0.3F);
            return;
        }
    }

    private static boolean openDoor(ServerLevel sl, ServerPlayer p, RandomSource r) {
        BlockPos c = p.blockPosition();
        for (int i = 0; i < 160; i++) {
            BlockPos pos = c.offset(r.nextInt(41) - 20, r.nextInt(9) - 4, r.nextInt(41) - 20);
            if (!sl.hasChunkAt(pos) || pos.distSqr(c) < 36.0D) {
                continue;
            }
            BlockState s = sl.getBlockState(pos);
            if (!s.is(BlockTags.WOODEN_DOORS) || s.getValue(DoorBlock.HALF) != DoubleBlockHalf.LOWER
                    || s.getValue(DoorBlock.OPEN)) {
                continue;
            }
            ((DoorBlock) s.getBlock()).setOpen(null, sl, s, pos, true);
            return true;
        }
        return false;
    }

    // ---------------- Mittens

    private static void mittensJoin(ServerLevel sl, List<ServerPlayer> players, long now) {
        if (mittensActive) {
            return;
        }
        for (ServerPlayer p : players) {
            Long joined = JOINED.get(p.getUUID());
            if (joined != null && now - joined >= Balance.MITTENS_JOIN_DELAY) {
                mittensActive = true;
                JOINED.clear();
                sl.getServer().getPlayerList().broadcastSystemMessage(
                        Component.literal("Mittens entrou no jogo").withStyle(ChatFormatting.YELLOW), false);
                return;
            }
        }
    }

    private static void mittensEvent(ServerLevel sl, ExessData data, List<ServerPlayer> players, long now,
                                     long day, RandomSource r) {
        if (!mittensActive) {
            return;
        }
        long block = day / Balance.MITTENS_EVENT_DAYS;
        if (block >= 1L && block > data.timer("mittens_block", 0L)) {
            data.setTimer("mittens_block", block);
            data.setTimer("mittens_at", now + Balance.MITTENS_WAIT_TICKS);
        }
        long at = data.timer("mittens_at", -1L);
        if (at < 0L || now < at) {
            return;
        }
        data.setTimer("mittens_at", -1L);
        if (exists(sl, MittensEntity.class)) {
            return;
        }
        mittensAppear(sl, players.get(r.nextInt(players.size())), now, r);
    }

    private static void mittensAppear(ServerLevel sl, ServerPlayer p, long now, RandomSource r) {
        Long dig = LAST_DIG.get(p.getUUID());
        if (dig != null && now - dig < Balance.MITTENS_RECENT_DIG_TICKS && !sl.canSeeSky(p.blockPosition())
                && chaseBehind(sl, p)) {
            return;
        }
        int roll = r.nextInt(100);
        BlockPos pos = null;
        if (roll < 35) {
            if (r.nextFloat() < Balance.MITTENS_ENTRANCE_EMPTY) {
                return; // entrada da casa vazia desta vez
            }
            pos = Spots.entrance(sl, p, r);
        } else if (roll < 55) {
            pos = Spots.behindTree(sl, p, r);
        } else if (roll < 65) {
            pos = behindPlayer(sl, p);
        } else if (roll >= 80 && !sl.canSeeSky(p.blockPosition())) {
            pos = Spots.cave(sl, p, 10, 40, r, 2);
        }
        if (pos == null) {
            pos = Spots.around(sl, p, 60, 90, r);
        }
        if (pos != null) {
            ModEntities.MITTENS.get().spawn(sl, pos, MobSpawnType.EVENT);
        }
    }

    private static boolean chaseBehind(ServerLevel sl, ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        double hx = look.x;
        double hz = look.z;
        double len = Math.sqrt(hx * hx + hz * hz);
        if (len < 0.01D) {
            return false;
        }
        hx /= len;
        hz /= len;
        for (int d : new int[]{6, 5, 7, 4}) {
            int x = (int) Math.floor(p.getX() - hx * d);
            int z = (int) Math.floor(p.getZ() - hz * d);
            Integer y = Spots.findStandY(sl, x, z, p.blockPosition().getY(), 2);
            if (y != null) {
                MittensEntity m = ModEntities.MITTENS.get().spawn(sl, new BlockPos(x, y, z), MobSpawnType.EVENT);
                if (m != null) {
                    m.setChase(true);
                    return true;
                }
            }
        }
        return false;
    }

    private static BlockPos behindPlayer(ServerLevel sl, ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        BlockPos pos = BlockPos.containing(p.getX() - look.x * 2.5D, p.getY(), p.getZ() - look.z * 2.5D);
        if (!sl.getBlockState(pos).isAir() || !sl.getBlockState(pos.above()).isAir()) {
            return null;
        }
        return pos;
    }

    // ---------------- fase final do Gato

    private static void catEvent(ServerLevel sl, ServerPlayer p, RandomSource r) {
        int roll = r.nextInt(100);
        if (roll < 35) {
            if (!exists(sl, MittensEntity.class)) {
                BlockPos pos = behindPlayer(sl, p);
                if (pos != null) {
                    ModEntities.MITTENS.get().spawn(sl, pos, MobSpawnType.EVENT);
                }
            }
        } else if (roll < 60) {
            List<EntityType<? extends Mob>> types = List.of(
                    EntityType.BLAZE, EntityType.WITHER_SKELETON, EntityType.MAGMA_CUBE, EntityType.ZOMBIFIED_PIGLIN);
            for (int i = 0; i < 3; i++) {
                BlockPos pos = Spots.around(sl, p, 6, 12, r);
                if (pos != null) {
                    types.get(r.nextInt(types.size())).spawn(sl, pos, MobSpawnType.EVENT);
                }
            }
        } else if (roll < 80) {
            bedAndFire(sl, p, r);
        } else {
            HoleTask.start(p);
        }
    }

    private static void bedAndFire(ServerLevel sl, ServerPlayer p, RandomSource r) {
        BlockPos bed = p.getRespawnPosition();
        if (bed == null || p.getRespawnDimension() != Level.OVERWORLD || !sl.hasChunkAt(bed)) {
            return;
        }
        BlockState state = sl.getBlockState(bed);
        if (!(state.getBlock() instanceof BedBlock) || !state.is(BlockTags.BEDS)) return;
        Direction facing = state.getValue(BedBlock.FACING);
        BlockPos other = bed.relative(state.getValue(BedBlock.PART) == BedPart.HEAD ? facing.getOpposite() : facing);
        if (!sl.hasChunkAt(other) || !sl.getBlockState(other).is(state.getBlock())) return;
        BlockPos min = bed.offset(-16, -7, -16);
        BlockPos max = bed.offset(16, 8, 16);
        if (!WorldSafety.allowArea(sl, min, max, Cause.FIRE, null)
                || !WorldSafety.naturalArea(sl, min, max, Set.of(bed, other))
                || !WorldSafety.allowChange(sl, bed, Blocks.AIR.defaultBlockState(), Cause.BED, null)
                || !WorldSafety.allowChange(sl, other, Blocks.AIR.defaultBlockState(), Cause.BED, null)) return;
        sl.destroyBlock(bed, false);
        for (int i = 0; i < 60; i++) {
            BlockPos f = bed.offset(r.nextInt(17) - 8, r.nextInt(5) - 1, r.nextInt(17) - 8);
            if (sl.hasChunkAt(f) && sl.isEmptyBlock(f) && BaseFireBlock.canBePlacedAt(sl, f, Direction.UP)) {
                BlockState fire = BaseFireBlock.getState(sl, f);
                if (WorldSafety.allowChange(sl, f, fire, Cause.FIRE, null)) sl.setBlockAndUpdate(f, fire);
            }
        }
    }

    // ============================================================ DIMENSAO LEVY EVIL

    private static void levyTick(ServerLevel sl, ExessData data, long now) {
        if (now % 20L == 0L) {
            for (ServerPlayer p : sl.players()) {
                if (!p.isSpectator()) {
                    LevyStructures.tick(sl, data, p);
                }
            }
        }
        if (now % Balance.CHECK_INTERVAL != 0L) {
            return;
        }
        RandomSource r = sl.random;
        for (ServerPlayer p : sl.players()) {
            if (p.isSpectator()) {
                continue;
            }
            UUID id = p.getUUID();
            LEVY_ENTER.putIfAbsent(id, now);
            long entered = LEVY_ENTER.get(id);

            // eventos psicologicos (raros e imprevisiveis)
            if (r.nextFloat() < Balance.LEVY_SILHOUETTE_CHANCE) {
                BlockPos pos = Spots.around(sl, p, 30, 45, r);
                if (pos != null) {
                    KingEntity k = ModEntities.KING.get().spawn(sl, pos, MobSpawnType.EVENT);
                    if (k != null) {
                        k.setFog(true);
                    }
                }
            }
            if (r.nextFloat() < Balance.LEVY_NEAR_SOUND_CHANCE) {
                pieceSound(sl, p, r, nextPieceSound(r), 3, 8);
            }
            if (r.nextFloat() < Balance.LEVY_RUMBLE_CHANCE) {
                SoundEvent s = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(RUMBLES[r.nextInt(RUMBLES.length)]));
                if (s != null) {
                    p.playNotifySound(s, SoundSource.AMBIENT, 0.8F, 0.5F + r.nextFloat() * 0.3F);
                }
            }
            List<BlockPos> markers = LEVY_MARKERS.computeIfAbsent(id, k -> new ArrayList<>());
            Vec3 look = p.getLookAngle();
            if (markers.size() < 6 && r.nextFloat() < Balance.LEVY_MARKER_CHANCE) {
                BlockPos pos = Spots.around(sl, p, 15, 30, r);
                if (pos != null && inFront(look, p, pos) < 0.3D && sl.getFluidState(pos.below()).isEmpty()) {
                    LevyStructures.marker(sl, pos);
                    markers.add(pos);
                }
            }
            if (!markers.isEmpty() && r.nextFloat() < Balance.LEVY_SHIFT_CHANCE) {
                int i = r.nextInt(markers.size());
                BlockPos m = markers.get(i);
                if (m.distSqr(p.blockPosition()) > 25.0D * 25.0D || inFront(look, p, m) < 0.0D) {
                    int nx = m.getX() + r.nextInt(13) - 6;
                    int nz = m.getZ() + r.nextInt(13) - 6;
                    if (sl.hasChunkAt(new BlockPos(nx, 64, nz))) {
                        BlockPos np = sl.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(nx, 0, nz));
                        if (sl.getFluidState(np.below()).isEmpty()) {
                            if (LevyStructures.marker(sl, np)) {
                                if (LevyStructures.eraseMarker(sl, m)) {
                                    markers.set(i, np);
                                } else {
                                    LevyStructures.eraseMarker(sl, np);
                                }
                            }
                        }
                    }
                }
            }

            // Levy Evil: so depois de 5 minutos, depois de 8 a 15 em 8 a 15
            long next = LEVY_NEXT.computeIfAbsent(id, k -> entered + Balance.LEVY_FIRST_DELAY);
            if (now >= next) {
                LEVY_NEXT.put(id, now + Balance.LEVY_GAP_MIN + r.nextInt(Balance.LEVY_GAP_RANDOM));
                boolean near = !sl.getEntitiesOfClass(LevyEvilEntity.class, p.getBoundingBox().inflate(150.0D)).isEmpty();
                if (!near && r.nextFloat() < Balance.LEVY_SPAWN_CHANCE) {
                    BlockPos pos = Spots.levySpot(sl, p, r, LEVY_LAST.get(id));
                    if (pos != null && ModEntities.LEVY_EVIL.get().spawn(sl, pos, MobSpawnType.EVENT) != null) {
                        LEVY_LAST.put(id, pos);
                    }
                }
            }

            // Rainha Branca: depois de 20 minutos la dentro, ela leva o jogador de volta
            if (now - entered >= Balance.LEVY_WQ_DELAY && r.nextFloat() < Balance.LEVY_WQ_CHANCE
                    && !exists(sl, WhiteQueenEntity.class)) {
                BlockPos pos = Spots.around(sl, p, Balance.WQ_DIST_MIN, Balance.WQ_DIST_MAX, r);
                if (pos != null && ModEntities.WHITE_QUEEN.get().spawn(sl, pos, MobSpawnType.EVENT) != null) {
                    LEVY_ENTER.put(id, now);
                }
            }
        }
    }

    /** Quanto o ponto esta "na frente" do jogador (1 = bem na frente, -1 = atras). */
    private static double inFront(Vec3 look, ServerPlayer p, BlockPos pos) {
        Vec3 to = new Vec3(pos.getX() + 0.5D - p.getX(), 0.0D, pos.getZ() + 0.5D - p.getZ()).normalize();
        return look.x * to.x + look.z * to.z;
    }

    // ============================================================ comandos de teste

    /**
     * /exess status | gato | levy | voltar
     * /exess invocar peao|rainha|torre|bispo|cavalo|mittens|nightmare|rei|levy|rainhabranca
     */
    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("exess")
                .requires(src -> src.hasPermission(2));

        root.then(Commands.literal("gato").executes(ctx -> {
            ServerLevel sl = ctx.getSource().getServer().overworld();
            ExessData d = ExessData.get(sl);
            d.catForce = true;
            d.setDirty();
            ctx.getSource().sendSuccess(() -> Component.literal("Fase final do Gato ligada."), true);
            return 1;
        }));

        root.then(Commands.literal("levy").executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            if (p.level().dimension() == Levy.LEVY) {
                ctx.getSource().sendSuccess(() -> Component.literal("Voce ja esta na Levy Evil. Use /exess voltar."), false);
            } else {
                Levy.travel(p);
            }
            return 1;
        }));
        root.then(Commands.literal("voltar").executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            if (p.level().dimension() == Levy.LEVY) {
                Levy.travel(p);
            } else {
                ctx.getSource().sendSuccess(() -> Component.literal("Voce nao esta na Levy Evil."), false);
            }
            return 1;
        }));

        root.then(Commands.literal("status").executes(ctx -> {
            ServerLevel sl = ctx.getSource().getServer().overworld();
            ExessData d = ExessData.get(sl);
            long dt = sl.getDayTime();
            long day = dt / 24000L;
            String msg = "Dia " + (day + 1L)
                    + " | noite: " + ((dt % 24000L) >= 13000L ? "sim" : "nao")
                    + " | Mittens entrou: " + (mittensActive ? "sim" : "nao")
                    + " | Peao ja apareceu: " + (d.timer("pawn_seen", 0L) == 1L ? "sim" : "nao")
                    + " | Rainha marcada: " + (d.queenAt >= 0L ? "sim" : "nao")
                    + " | Rei pendente: " + (d.timer("king_pending", 0L) == 1L ? "sim" : "nao")
                    + " | aparicoes esta noite: " + (d.timer("night_idx", -1L) == day ? d.timer("night_count", 0L) : 0L)
                    + " | em campo: peao " + count(sl, PawnEntity.class)
                    + ", rainha " + count(sl, QueenEntity.class)
                    + ", torre " + count(sl, RookEntity.class)
                    + ", bispo " + count(sl, BishopEntity.class)
                    + ", cavalo " + count(sl, KnightEntity.class)
                    + ", rei " + count(sl, KingEntity.class)
                    + ", rainha branca " + count(sl, WhiteQueenEntity.class)
                    + ", mittens " + count(sl, MittensEntity.class)
                    + ", nightmare " + count(sl, NightmareMittensEntity.class);
            ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
            return 1;
        }));

        LiteralArgumentBuilder<CommandSourceStack> summon = Commands.literal("invocar");
        for (String name : List.of("peao", "rainha", "torre", "bispo", "cavalo", "mittens", "nightmare", "rei",
                "levy", "rainhabranca")) {
            summon.then(Commands.literal(name).executes(ctx -> summon(ctx.getSource(), name)));
        }
        root.then(summon);
        event.getDispatcher().register(root);
    }

    private static int summon(CommandSourceStack src, String name) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        ServerLevel sl = p.serverLevel();
        BlockPos pos = Spots.around(sl, p, 10, 16, sl.random);
        if (pos == null) {
            pos = p.blockPosition();
        }
        EntityType<? extends Mob> type = switch (name) {
            case "peao" -> ModEntities.PAWN.get();
            case "rainha" -> ModEntities.QUEEN.get();
            case "torre" -> ModEntities.ROOK.get();
            case "bispo" -> ModEntities.BISHOP.get();
            case "cavalo" -> ModEntities.KNIGHT.get();
            case "nightmare" -> ModEntities.NIGHTMARE.get();
            case "rei" -> ModEntities.KING.get();
            case "levy" -> ModEntities.LEVY_EVIL.get();
            case "rainhabranca" -> ModEntities.WHITE_QUEEN.get();
            default -> ModEntities.MITTENS.get();
        };
        type.spawn(sl, pos, MobSpawnType.COMMAND);
        return 1;
    }
}
