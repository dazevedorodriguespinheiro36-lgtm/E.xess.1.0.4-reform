package com.exess.mod;

import com.exess.mod.item.ClockItem;
import com.exess.mod.item.FlashlightItem;
import com.exess.mod.item.RadarItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ExessMod.MODID);

    public static final RegistryObject<Item> PAWN_EGG = ITEMS.register("pawn_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.PAWN, 0x111111, 0xDDDDDD, new Item.Properties()));
    public static final RegistryObject<Item> ROOK_EGG = ITEMS.register("rook_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.ROOK, 0x222222, 0xAA0000, new Item.Properties()));
    public static final RegistryObject<Item> QUEEN_EGG = ITEMS.register("queen_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.QUEEN, 0x000000, 0x8800AA, new Item.Properties()));
    public static final RegistryObject<Item> BISHOP_EGG = ITEMS.register("bishop_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.BISHOP, 0x111111, 0x2255AA, new Item.Properties()));
    public static final RegistryObject<Item> KNIGHT_EGG = ITEMS.register("knight_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.KNIGHT, 0x111111, 0x22AA55, new Item.Properties()));
    public static final RegistryObject<Item> MITTENS_EGG = ITEMS.register("mittens_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.MITTENS, 0xD9A066, 0xFF0000, new Item.Properties()));

    public static final RegistryObject<Item> NIGHTMARE_EGG = ITEMS.register("nightmare_mittens_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NIGHTMARE, 0x000000, 0xFFFFFF, new Item.Properties()));
    public static final RegistryObject<Item> KING_EGG = ITEMS.register("king_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.KING, 0x000000, 0x555555, new Item.Properties()));

    public static final RegistryObject<Item> LEVY_EGG = ITEMS.register("levy_evil_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.LEVY_EVIL, 0x5A0000, 0xD9A38A, new Item.Properties()));
    public static final RegistryObject<Item> WHITE_QUEEN_EGG = ITEMS.register("white_queen_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.WHITE_QUEEN, 0xEEEEEE, 0x888888, new Item.Properties()));

    public static final RegistryObject<Item> FLASHLIGHT = ITEMS.register("flashlight",
            () -> new FlashlightItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> RADAR = ITEMS.register("radar",
            () -> new RadarItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> POCKET_WATCH = ITEMS.register("pocket_watch",
            () -> new ClockItem(new Item.Properties().stacksTo(1)));
}
