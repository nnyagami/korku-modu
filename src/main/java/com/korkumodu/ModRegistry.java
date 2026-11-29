package com.korkumodu;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Mod içeriklerinin (eşya ve özel sesler) kaydı. */
public final class ModRegistry {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, "korkumodu");
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "korkumodu");

    public static final RegistryObject<Item> NOT = ITEMS.register("kayit_notu", NotItem::new);

    public static final RegistryObject<SoundEvent> FISILTI = sound("whisper");
    public static final RegistryObject<SoundEvent> UGULTU = sound("drone");
    public static final RegistryObject<SoundEvent> KALP = sound("heartbeat");
    public static final RegistryObject<SoundEvent> CARPMA = sound("slam");
    public static final RegistryObject<SoundEvent> ZIL = sound("chime");

    private ModRegistry() {}

    private static RegistryObject<SoundEvent> sound(String ad) {
        ResourceLocation loc = new ResourceLocation("korkumodu", ad);
        return SOUNDS.register(ad, () -> SoundEvent.createVariableRangeEvent(loc));
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        SOUNDS.register(bus);
    }
}
