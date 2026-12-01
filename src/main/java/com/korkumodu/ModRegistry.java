package com.korkumodu;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Mod içeriklerinin (eşya, yaratık ve özel sesler) kaydı. */
public final class ModRegistry {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, "korkumodu");
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "korkumodu");
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "korkumodu");

    public static final RegistryObject<Item> NOT = ITEMS.register("kayit_notu", NotItem::new);
    public static final RegistryObject<Item> HAC = ITEMS.register("koruyucu_hac", HacItem::new);

    public static final RegistryObject<EntityType<Fisildayan>> FISILDAYAN = ENTITIES.register("fisildayan",
            () -> EntityType.Builder.of(Fisildayan::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .build("korkumodu:fisildayan"));

    public static final RegistryObject<EntityType<Kirkayak>> KIRKAYAK = ENTITIES.register("kirkayak",
            () -> EntityType.Builder.of(Kirkayak::new, MobCategory.MONSTER)
                    .sized(2.8f, 1.5f)
                    .clientTrackingRange(8)
                    .build("korkumodu:kirkayak"));

    public static final RegistryObject<EntityType<Bakan>> BAKAN = ENTITIES.register("bakan",
            () -> EntityType.Builder.of(Bakan::new, MobCategory.MISC)
                    .sized(0.6f, 1.95f)
                    .build("korkumodu:bakan"));

    public static final RegistryObject<SoundEvent> FISILTI = sound("whisper");
    public static final RegistryObject<SoundEvent> UGULTU = sound("drone");
    public static final RegistryObject<SoundEvent> KALP = sound("heartbeat");
    public static final RegistryObject<SoundEvent> CARPMA = sound("slam");
    public static final RegistryObject<SoundEvent> ZIL = sound("chime");
    public static final RegistryObject<SoundEvent> KIRK_TIK = sound("kirkayak_tik");
    public static final RegistryObject<SoundEvent> JUMP_ULU = sound("jumpscare_ulu");
    public static final RegistryObject<SoundEvent> JUMP_BAS_TIZ = sound("jumpscare_bas_tiz");
    public static final RegistryObject<SoundEvent> FIS_ADIM = sound("fisildayan_adim");
    public static final RegistryObject<SoundEvent> FISILDAYAN_CAGRI = sound("fisildayan_cagri");
    public static final RegistryObject<SoundEvent> KAPI_VURUS = sound("kapi_vurus");
    public static final RegistryObject<SoundEvent> KAPI_GICIRTI = sound("kapi_gicirti");
    public static final RegistryObject<SoundEvent> KAPI_KILIT = sound("kapi_kilit");
    public static final RegistryObject<SoundEvent> ZINCIR = sound("zincir_salinti");
    public static final RegistryObject<SoundEvent> STATIK_RADYO = sound("statik_radyo");
    public static final RegistryObject<SoundEvent> NEFES_YAKIN = sound("nefes_yakin");
    public static final RegistryObject<SoundEvent> CAM_CATLAMA = sound("cam_catlama");
    public static final RegistryObject<SoundEvent> TAS_DUSME = sound("tas_dusme");
    public static final RegistryObject<SoundEvent> UZAK_KIKIRTI = sound("uzak_kikirti");
    public static final RegistryObject<SoundEvent> PIYANO_UZAK = sound("piyano_uzak");
    public static final RegistryObject<SoundEvent> RUZGAR = sound("ruzgar_ugultu");
    public static final RegistryObject<SoundEvent> AYAK_MERDIVEN = sound("ayak_merdiven");
    public static final RegistryObject<SoundEvent> KULAK_CINLAMASI = sound("kulak_cinlamasi");
    public static final RegistryObject<SoundEvent> KEMIK_CITIRTI = sound("kemik_citirti");

    private ModRegistry() {}

    private static RegistryObject<SoundEvent> sound(String ad) {
        ResourceLocation loc = new ResourceLocation("korkumodu", ad);
        return SOUNDS.register(ad, () -> SoundEvent.createVariableRangeEvent(loc));
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        ENTITIES.register(bus);
        SOUNDS.register(bus);
    }
}
