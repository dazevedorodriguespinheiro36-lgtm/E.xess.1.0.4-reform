package com.exess.mod;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ExessMod.MODID);

    public static final RegistryObject<SoundEvent> RADAR_BEEP = SOUNDS.register("radar_beep",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ExessMod.MODID, "radar_beep")));
    public static final RegistryObject<SoundEvent> RADAR_ON = SOUNDS.register("radar_on",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ExessMod.MODID, "radar_on")));
}
