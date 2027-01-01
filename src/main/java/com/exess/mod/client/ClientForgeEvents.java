package com.exess.mod.client;

import com.exess.mod.ExessMod;
import com.exess.mod.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Cor do ceu/nevoa e tela vermelha enquanto o efeito Pesadelo esta ativo. */
@Mod.EventBusSubscriber(modid = ExessMod.MODID, value = Dist.CLIENT)
public class ClientForgeEvents {

    private static MobEffectInstance nightmare() {
        Player p = Minecraft.getInstance().player;
        return p == null ? null : p.getEffect(ModEffects.NIGHTMARE.get());
    }

    @SubscribeEvent
    public static void fog(ViewportEvent.ComputeFogColor event) {
        MobEffectInstance fx = nightmare();
        if (fx == null) {
            return;
        }
        if (fx.getAmplifier() >= 1) {
            event.setRed(0.22F);
            event.setGreen(0.0F);
            event.setBlue(0.0F);
        } else {
            event.setRed(0.12F);
            event.setGreen(0.02F);
            event.setBlue(0.14F);
        }
    }

    @SubscribeEvent
    public static void overlay(RenderGuiEvent.Post event) {
        MobEffectInstance fx = nightmare();
        if (fx == null) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();
        g.fill(0, 0, w, h, fx.getAmplifier() >= 1 ? 0xB8300000 : 0x2A150020);
    }

    /**
     * Evento de silencio: enquanto o efeito durar, musica e sons ambientes sao cortados.
     * Nos ultimos 8 segundos eles voltam aos poucos. Sons importantes (interface, dano, avisos) nao sao tocados.
     */
    @SubscribeEvent
    public static void onSound(PlaySoundEvent event) {
        SoundInstance snd = event.getSound();
        Player p = Minecraft.getInstance().player;
        if (snd == null || p == null) {
            return;
        }
        MobEffectInstance fx = p.getEffect(ModEffects.SILENCE.get());
        if (fx == null) {
            return;
        }
        SoundSource src = snd.getSource();
        if (src != SoundSource.MUSIC && src != SoundSource.AMBIENT) {
            return;
        }
        double cancel = fx.getDuration() > 160 ? 1.0D : fx.getDuration() / 160.0D;
        if (Math.random() < cancel) {
            event.setSound(null);
        }
    }
}
