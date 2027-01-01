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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ExessMod.MODID);

    public static final RegistryObject<EntityType<PawnEntity>> PAWN = ENTITIES.register("pawn",
            () -> EntityType.Builder.of(PawnEntity::new, MobCategory.MONSTER)
                    .sized(0.95f, 2.0f).clientTrackingRange(10).build("pawn"));

    public static final RegistryObject<EntityType<RookEntity>> ROOK = ENTITIES.register("rook",
            () -> EntityType.Builder.of(RookEntity::new, MobCategory.MONSTER)
                    .sized(1.3f, 2.5f).clientTrackingRange(10).build("rook"));

    public static final RegistryObject<EntityType<QueenEntity>> QUEEN = ENTITIES.register("queen",
            () -> EntityType.Builder.of(QueenEntity::new, MobCategory.MONSTER)
                    .sized(1.4f, 3.2f).clientTrackingRange(10).build("queen"));

    public static final RegistryObject<EntityType<BishopEntity>> BISHOP = ENTITIES.register("bishop",
            () -> EntityType.Builder.of(BishopEntity::new, MobCategory.MONSTER)
                    .sized(1.1f, 2.6f).clientTrackingRange(10).build("bishop"));

    public static final RegistryObject<EntityType<KnightEntity>> KNIGHT = ENTITIES.register("knight",
            () -> EntityType.Builder.of(KnightEntity::new, MobCategory.MONSTER)
                    .sized(1.1f, 2.4f).clientTrackingRange(10).build("knight"));

    public static final RegistryObject<EntityType<MittensEntity>> MITTENS = ENTITIES.register("mittens",
            () -> EntityType.Builder.of(MittensEntity::new, MobCategory.MONSTER)
                    .sized(1.1f, 2.0f).clientTrackingRange(10).build("mittens"));

    public static final RegistryObject<EntityType<NightmareMittensEntity>> NIGHTMARE = ENTITIES.register("nightmare_mittens",
            () -> EntityType.Builder.of(NightmareMittensEntity::new, MobCategory.MONSTER)
                    .sized(1.0f, 2.2f).clientTrackingRange(10).build("nightmare_mittens"));

    public static final RegistryObject<EntityType<KingEntity>> KING = ENTITIES.register("king",
            () -> EntityType.Builder.of(KingEntity::new, MobCategory.MONSTER)
                    .sized(0.9f, 2.8f).clientTrackingRange(10).build("king"));

    public static final RegistryObject<EntityType<LevyEvilEntity>> LEVY_EVIL = ENTITIES.register("levy_evil",
            () -> EntityType.Builder.of(LevyEvilEntity::new, MobCategory.MONSTER)
                    .sized(1.2f, 2.6f).clientTrackingRange(10).build("levy_evil"));

    public static final RegistryObject<EntityType<WhiteQueenEntity>> WHITE_QUEEN = ENTITIES.register("white_queen",
            () -> EntityType.Builder.of(WhiteQueenEntity::new, MobCategory.MONSTER)
                    .sized(1.3f, 3.0f).clientTrackingRange(10).build("white_queen"));
}
