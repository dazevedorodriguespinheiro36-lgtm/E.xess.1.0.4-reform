package com.exess.mod.item;

import com.exess.mod.Balance;
import com.exess.mod.ModSounds;
import com.exess.mod.entity.ChessEntity;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Radar: botao direito liga/desliga. Ligado (no inventario), apita mais rapido quanto mais
 * perto estiver uma peca (ou quando uma peca aparece em algum canto).
 */
public class RadarItem extends Item {

    public RadarItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            CompoundTag tag = stack.getOrCreateTag();
            boolean on = !tag.getBoolean("On");
            tag.putBoolean("On", on);
            player.displayClientMessage(Component.literal(on ? "Radar ligado" : "Radar desligado"), true);
            if (on && player instanceof ServerPlayer sp) {
                sp.playNotifySound(ModSounds.RADAR_ON.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof ServerPlayer sp)) {
            return;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.getBoolean("On")) {
            return;
        }
        long time = level.getGameTime();
        if (time % 4 != 0) {
            return;
        }
        List<ChessEntity> found = level.getEntitiesOfClass(ChessEntity.class,
                sp.getBoundingBox().inflate(Balance.RADAR_RANGE));
        if (found.isEmpty()) {
            return;
        }
        double best = Double.MAX_VALUE;
        for (ChessEntity c : found) {
            best = Math.min(best, Math.sqrt(c.distanceToSqr(sp)));
        }
        int interval;
        if (best < 10.0D) {
            interval = 4;
        } else if (best < 25.0D) {
            interval = 12;
        } else if (best < 50.0D) {
            interval = 20;
        } else if (best < 90.0D) {
            interval = 36;
        } else {
            interval = 60;
        }
        if (time % interval == 0) {
            float pitch = 0.9F + (float) Math.max(0.0D, 1.0D - best / Balance.RADAR_RANGE) * 0.6F;
            sp.playNotifySound(ModSounds.RADAR_BEEP.get(), SoundSource.PLAYERS, 0.8F, pitch);
        }
    }
}
