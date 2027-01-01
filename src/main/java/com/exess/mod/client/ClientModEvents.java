package com.exess.mod.client;

import com.exess.mod.ExessMod;
import com.exess.mod.ModEntities;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ExessMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(ExessMod.MODID, "textures/entity/" + name + ".png");
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        // altura em blocos; largura = altura x proporcao da imagem
        event.registerEntityRenderer(ModEntities.PAWN.get(),
                ctx -> new BillboardRenderer<>(ctx, tex("pawn"), 2.0F * 0.500F, 2.0F));
        event.registerEntityRenderer(ModEntities.ROOK.get(),
                ctx -> new BillboardRenderer<>(ctx, tex("rook"), 2.5F * 0.551F, 2.5F));
        event.registerEntityRenderer(ModEntities.QUEEN.get(),
                ctx -> new BillboardRenderer<>(ctx, tex("queen"), 3.2F * 0.379F, 3.2F));
        event.registerEntityRenderer(ModEntities.BISHOP.get(),
                ctx -> new BillboardRenderer<>(ctx, tex("bishop"), 2.6F * 0.574F, 2.6F));
        event.registerEntityRenderer(ModEntities.KNIGHT.get(),
                ctx -> new BillboardRenderer<>(ctx, tex("knight"), 2.4F * 0.529F, 2.4F));
        event.registerEntityRenderer(ModEntities.MITTENS.get(),
                ctx -> new BillboardRenderer<>(ctx, tex("mittens"), 2.0F * 0.555F, 2.0F));
        event.registerEntityRenderer(ModEntities.NIGHTMARE.get(),
                ctx -> new BillboardRenderer<>(ctx, tex("nightmare"), 2.2F * 0.547F, 2.2F));
        event.registerEntityRenderer(ModEntities.KING.get(),
                ctx -> new BillboardRenderer<>(ctx, tex("king"), 2.8F * 0.400F, 2.8F));
        event.registerEntityRenderer(ModEntities.LEVY_EVIL.get(),
                ctx -> new BillboardRenderer<>(ctx, tex("levy_evil"), 2.6F * 0.980F, 2.6F));
        event.registerEntityRenderer(ModEntities.WHITE_QUEEN.get(),
                ctx -> new BillboardRenderer<>(ctx, tex("white_queen"), 3.0F * 0.449F, 3.0F));
    }
}
