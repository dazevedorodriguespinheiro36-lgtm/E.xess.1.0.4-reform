package com.exess.mod;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ExessMod.MODID);

    /** Nivel 0 = presenca da Rainha (ceu roxo/escuro). Nivel 1 = pesadelo vermelho da Mittens. */
    public static final RegistryObject<MobEffect> NIGHTMARE = EFFECTS.register("nightmare",
            () -> new SimpleEffect(0x550000));

    /** Evento de silencio: o cliente suspende musica e sons ambientes enquanto durar. */
    public static final RegistryObject<MobEffect> SILENCE = EFFECTS.register("silence",
            () -> new SimpleEffect(0x222222));

    public static class SimpleEffect extends MobEffect {
        public SimpleEffect(int color) {
            super(MobEffectCategory.NEUTRAL, color);
        }
    }
}
