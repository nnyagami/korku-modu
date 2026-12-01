package com.korkumodu;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod("korkumodu")
public class KorkuModu {

    private final Map<UUID, PlayerState> durumlar = new HashMap<>();

    public KorkuModu() {
        Net.register();
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModRegistry.register(bus);
        bus.addListener(this::olusturAtributlar);
        bus.addListener(this::sekmeIcerigi);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (!(e.player instanceof ServerPlayer p)) return;

        PlayerState st = durumlar.computeIfAbsent(p.getUUID(), k -> new PlayerState());
        ServerLevel level = p.serverLevel();

        // Yaklaşan adımlar her tick ilerler
        Olaylar.siraIsle(p, level, st);

        // Kayıt notu alındıysa oyuncu uyanır ve eve döner
        Mekan.cikisKontrol(p);
        // Mekanda döngüsel kenarlar ve hazır olunca bekleyen ziyaret
        Mekan.dongu(p);
        Mekan.bekleyenKontrol(p, st);

        // Gecikmeli jumpscare ("ARKANDAYIM" satırından sonra) ve planlı sohbet satırları
        long zt = level.getGameTime();
        if (st.bekleyenJumpscare > 0 && zt >= st.bekleyenJumpscare) {
            st.bekleyenJumpscare = 0L;
            Net.jumpscare(p, st.bekleyenJumpscareTur);
        }
        if (st.planliMetin != null && zt >= st.planliZaman) {
            Flawer.konus(p, st.planliMetin);
            st.planliMetin = null;
        }

        if (p.tickCount % 5 != 0) return;

        long t = level.getDayTime() % 24000L;
        boolean gece = t >= 13000L && t <= 23000L;

        // Uyanma tetikleyicisi: uyku bitince
        boolean uyuyor = p.isSleeping();
        if (st.onceUyuyordu && !uyuyor) st.uyandi = true;
        st.onceUyuyordu = uyuyor;

        korkuGuncelle(p, level, st, gece);
        Mekan.tick(p, level);
        Mekan.finalKontrol(p, st);

        if (st.golgeId != null) {
            Gozetleyici.yonet(p, level, gece, st);
        }
        if (st.fisId != null) {
            FisildayanYonetici.yonet(p, level, gece, st);
        }
        if (st.kirkId != null) {
            KirkayakYonetici.yonet(p, level, st);
        }

        if (p.tickCount % 100 != 0) return; // her 5 saniyede bir

        if (!Mekan.icinde(p)) KirkayakYonetici.dene(p, level, p.getRandom(), st); // mekanda kırkayak doğmaz
        Mekan.dene(p, level, st, gece);
        if (Mekan.icinde(p)) return; // mekanın içinde dünya olayları yok

        int zorluk = Math.max(1, Math.min(3, Config.ZORLUK.get()));
        float zorlukCarpan = zorluk == 1 ? 0.6f : (zorluk == 3 ? 1.5f : 1.0f);
        float carpan = (float) (Config.YOGUNLUK.get() * zorlukCarpan * (1.0 + st.korku / 50.0));
        Olaylar.calistir(p, level, st, gece, carpan);
    }

    /** Korku seviyesi: gece, karanlık ve gözetleyici artırır; gündüz ve aydınlık azaltır. */
    private static void korkuGuncelle(ServerPlayer p, ServerLevel level, PlayerState st, boolean gece) {
        int isik = level.getMaxLocalRawBrightness(p.blockPosition());
        float d = gece ? 0.03f : -0.02f;
        if (isik < 6) d += 0.03f;
        if (st.golgeId != null) d += 0.04f;
        if (d > 0f && HacItem.bul(p) != null) d *= 0.6f; // haç korkuyu yavaşlatır

        st.korku = Math.max(0f, Math.min(100f, st.korku + d));

        if (++st.senkron >= 20) { // yaklaşık 5 saniyede bir istemciye gönder
            st.senkron = 0;
            Net.korku(p, st.korku);
        }
    }

    /** Sunucu tick'i: mekan odalarının kademeli inşasını ilerletir. */
    @SubscribeEvent
    public void onSunucuTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) {
            Mekan.kuyrukIsle();
        }
    }

    /** Kayıt notu toplanınca ilerlemeyi kaydet. */
    @SubscribeEvent
    public void onPickup(EntityItemPickupEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        ItemStack s = e.getItem().getItem();
        if (s.getItem() != ModRegistry.NOT.get()) return;
        Notlar.topla(p, s);
    }

    private void olusturAtributlar(EntityAttributeCreationEvent e) {
        e.put(ModRegistry.FISILDAYAN.get(), Fisildayan.ozellikler().build());
        e.put(ModRegistry.KIRKAYAK.get(), Kirkayak.ozellikler().build());
        e.put(ModRegistry.BAKAN.get(), Bakan.ozellikler().build());
    }

    private void sekmeIcerigi(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            e.accept(ModRegistry.NOT.get());
            e.accept(ModRegistry.HAC.get());
        }
    }

    /** Girişte kayıt ilerlemesini istemciye gönder ve flawer'ı Tab listesine ekle. */
    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Net.notDurumu(p, Notlar.bulunan(p));
        Flawer.sekmeyeEkle(p);
        Mekan.cikar(p); // çıkışta mekanda kalmışsa eve dön
    }

    /** Oyuncu yazınca flawer bazen cevap verir. */
    @SubscribeEvent
    public void onChat(ServerChatEvent e) {
        ServerPlayer p = e.getPlayer();
        PlayerState st = durumlar.get(p.getUUID());
        if (st == null) return;
        Flawer.sohbetCevabi(p, st, p.serverLevel().getGameTime());
    }

    /** Final flawer'ı oyuncu öldürürse hikâye biter. */
    @SubscribeEvent
    public void onOlum(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            Mekan.olumde(sp, durumlar.get(sp.getUUID()));
            return;
        }
        if (!(e.getEntity() instanceof Fisildayan f)) return;
        if (!f.getPersistentData().getBoolean(FisildayanYonetici.FINAL_ETIKET)) return;
        if (!(e.getSource().getEntity() instanceof ServerPlayer p)) return;
        Flawer.yendi(p, durumlar.get(p.getUUID()));
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        PlayerState st = durumlar.remove(p.getUUID());
        if (st != null && st.golgeId != null) {
            Entity golge = p.serverLevel().getEntity(st.golgeId);
            if (golge != null) golge.discard();
        }
        if (st != null && st.fisId != null) {
            Entity fis = p.serverLevel().getEntity(st.fisId);
            if (fis != null) fis.discard();
        }
        if (st != null && st.kirkId != null) {
            Entity kir = p.serverLevel().getEntity(st.kirkId);
            if (kir != null) kir.discard();
        }
    }
}
