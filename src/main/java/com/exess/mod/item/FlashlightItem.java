package com.exess.mod.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Lanterna: cada clique troca o nivel: 100% (15 blocos) > 65% (11) > 30% (6) > desligada.
 * A luz em si e colocada por FlashlightLight, seguindo a direcao da camera.
 */
public class FlashlightItem extends Item {
    private static final String[] NAMES = {"desligada", "100%", "65%", "30%"};

    public FlashlightItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            CompoundTag tag = stack.getOrCreateTag();
            int stage = (tag.getInt("Stage") + 1) % 4;
            tag.putInt("Stage", stage);
            SoundEvent click = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("minecraft:block.lever.click"));
            if (click != null) {
                level.playSound(null, player.blockPosition(), click, SoundSource.PLAYERS, 0.5F, 1.7F);
            }
            player.displayClientMessage(Component.literal("Lanterna: " + NAMES[stage]), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getInt("Stage") > 0;
    }
}
