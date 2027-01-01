package com.exess.mod;

import com.exess.mod.entity.ChessEntity;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ExessMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModEvents {

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.PAWN.get(), ChessEntity.baseAttributes().build());
        event.put(ModEntities.ROOK.get(), ChessEntity.baseAttributes().build());
        event.put(ModEntities.QUEEN.get(), ChessEntity.baseAttributes().build());
        event.put(ModEntities.BISHOP.get(), ChessEntity.baseAttributes().build());
        event.put(ModEntities.KNIGHT.get(), ChessEntity.baseAttributes().build());
        event.put(ModEntities.MITTENS.get(), ChessEntity.baseAttributes().build());
        event.put(ModEntities.NIGHTMARE.get(), ChessEntity.baseAttributes().build());
        event.put(ModEntities.KING.get(), ChessEntity.baseAttributes().build());
        event.put(ModEntities.LEVY_EVIL.get(), ChessEntity.baseAttributes().build());
        event.put(ModEntities.WHITE_QUEEN.get(), ChessEntity.baseAttributes().build());
    }

    @SubscribeEvent
    public static void tabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.PAWN_EGG);
            event.accept(ModItems.ROOK_EGG);
            event.accept(ModItems.QUEEN_EGG);
            event.accept(ModItems.BISHOP_EGG);
            event.accept(ModItems.KNIGHT_EGG);
            event.accept(ModItems.MITTENS_EGG);
            event.accept(ModItems.NIGHTMARE_EGG);
            event.accept(ModItems.KING_EGG);
            event.accept(ModItems.LEVY_EGG);
            event.accept(ModItems.WHITE_QUEEN_EGG);
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.FLASHLIGHT);
            event.accept(ModItems.RADAR);
            event.accept(ModItems.POCKET_WATCH);
        }
    }
}
