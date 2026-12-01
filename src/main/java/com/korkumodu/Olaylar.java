package com.korkumodu;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Gerilim olayları. Korku döngüsü: korku yükselir -> jumpscare (eşik aşılınca) -> korku düşer
 * ve rahatlama dönemi başlar -> tekrar yükselir. Araya sahte alarmlar girer.
 */
final class Olaylar {

    /** Jumpscare sonrası rahatlama süresi: 90 saniye (tick). */
    static final long RAHATLAMA_TICK = 90L * 20L;
    /** Jumpscare sonrası korku düşüşü. */
    static final float RAHATLAMA_DUSUS = 30f;

    /** Arkadan gelen sahte sesler (kapı, adım, düşen taş, kemik...). Kayıt sesleri hazır olduktan sonra çağrılır. */
    private static SoundEvent[] sahte() {
        return new SoundEvent[] {
            SoundEvents.ZOMBIE_STEP, SoundEvents.GRAVEL_STEP,
            SoundEvents.WOODEN_DOOR_OPEN, SoundEvents.WOODEN_DOOR_CLOSE,
            SoundEvents.CHEST_OPEN,
            ModRegistry.KAPI_VURUS.get(), ModRegistry.KAPI_GICIRTI.get(), ModRegistry.KAPI_KILIT.get(),
            ModRegistry.AYAK_MERDIVEN.get(), ModRegistry.TAS_DUSME.get(), ModRegistry.KEMIK_CITIRTI.get(),
            ModRegistry.CAM_CATLAMA.get(), ModRegistry.ZINCIR.get()
        };
    }

    private static final SoundEvent[] ADIM = {
        SoundEvents.ZOMBIE_STEP, SoundEvents.GRAVEL_STEP, SoundEvents.ZOMBIE_STEP
    };

    private Olaylar() {}

    /** Ortam sesleri (özel uğultu dahil). Kayıt sesleri tanımlandıktan sonra çağrılmalı. */
    private static SoundEvent[] ambient() {
        return new SoundEvent[] {
            SoundEvents.ENDERMAN_STARE, SoundEvents.GHAST_AMBIENT,
            SoundEvents.WITHER_AMBIENT, ModRegistry.UGULTU.get(),
            ModRegistry.RUZGAR.get(), ModRegistry.UZAK_KIKIRTI.get(), ModRegistry.PIYANO_UZAK.get(),
            ModRegistry.KULAK_CINLAMASI.get(), ModRegistry.STATIK_RADYO.get(), ModRegistry.NEFES_YAKIN.get()
        };
    }

    /** Her 5 saniyede bir çağrılır. */
    static void calistir(ServerPlayer p, ServerLevel level, PlayerState st, boolean gece, float carpan) {
        RandomSource r = p.getRandom();
        long zaman = level.getGameTime();
        boolean kisisel = Config.KISISEL_SAKALAR.get();
        String isim = Config.HEDEF_ISIM.get();
        boolean rahatlama = zaman < st.rahatlamaBitis;
        float k = st.korku;

        // 1) Ortam sesleri: rahatlama döneminde de çalabilir (sadece sessiz arka plan)
        if (r.nextFloat() < sans(gece ? 0.20f : 0.04f, carpan)) {
            SoundEvent[] amb = ambient();
            Net.ses(p, amb[r.nextInt(amb.length)], r.nextInt(361) - 180, 4 + r.nextInt(5),
                    1.0f, 0.6f + r.nextFloat() * 0.4f);
        }

        if (rahatlama) return;

        // 2) Arkadan sahte sesler
        if (gece && r.nextFloat() < sans(0.10f, carpan)) {
            Net.ses(p, pick(r, sahte()), r.nextInt(81) - 40, 4 + r.nextInt(6), 1.0f, 0.9f);
        }

        // 3) Sahte alarm: sert bir çarpma, sonra hiçbir şey (görüntü yok). Korkuyu tırmandırır.
        if (gece && k >= 35f && r.nextFloat() < sans(0.02f, carpan)) {
            Net.ses(p, ModRegistry.CARPMA.get(), r.nextInt(61) - 30, 5, 2.0f, 0.5f);
            st.korku = Math.min(100f, st.korku + 4f);
        }

        // 4) Yaklaşan adımlar: birkaç saniye içinde yaklaşıp kapıyı kapatır
        if (gece && st.adimKalan == 0 && r.nextFloat() < sans(0.05f, carpan)) {
            st.adimKalan = 6;
            st.adimSonraki = zaman;
            st.adimMesafe = 14f;
            st.adimAci = r.nextInt(41) - 20;
        }

        // 5) Arkadan kısık fısıltı
        if (gece && r.nextFloat() < sans(0.05f, carpan)) {
            Net.ses(p, ModRegistry.FISILTI.get(), r.nextInt(61) - 30, 3, 1.5f, 0.5f);
        }

        // 6) Meşalelerin düşmesi
        if (gece && Config.ISIK_SONDURME.get() && r.nextFloat() < sans(0.04f, carpan)) {
            isikSondur(p, level, r);
        }

        // 7) flawer sohbeti: her şey sohbet satırı olarak gelir
        if (r.nextFloat() < sans(0.06f, carpan)) {
            Flawer.mesaj(p, r);
        }

        // 8) Çok nadir kişisel şakalar
        if (kisisel && gece && r.nextFloat() < sans(0.012f, carpan)) {
            Flawer.konus(p, isim + ", arkana bak.");
        }
        if (kisisel && gece && r.nextFloat() < sans(0.006f, carpan)) {
            p.sendSystemMessage(Component.translatable("multiplayer.player.left", p.getDisplayName())
                    .withStyle(ChatFormatting.YELLOW));
            p.sendSystemMessage(Component.literal("<" + p.getName().getString() + "> neden arkamdasın"));
        }

        // 9) Ani karanlık (korku yüksekken)
        if (k > 25f && r.nextFloat() < sans(0.03f, carpan)) {
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, false));
        }

        // 10) Gözetleyici doğurma
        if (gece && Config.GOZETLEYICI.get() && st.golgeId == null
                && r.nextFloat() < sans(0.06f, carpan) && level.canSeeSky(p.blockPosition())) {
            Gozetleyici.dogur(p, level, r, st);
        }

        // 11) Fısıldayan: karanlıkta kovalar, ışıkta geri çekilir (final flawer yoksa)
        boolean finalUygun = Notlar.hepsiBulundu(p) && !Flawer.yenildi(p);
        if (gece && Config.FISILDAYAN.get() && st.fisId == null && zaman >= st.fisBekleme
                && !finalUygun
                && level.getMaxLocalRawBrightness(p.blockPosition()) < 6
                && r.nextFloat() < sans(0.05f, carpan)) {
            FisildayanYonetici.dogur(p, level, r, st);
        }

        // 11b) Final: tüm kayıtlar bulununca gece gelen flawer (yenilebilir)
        if (gece && Config.FISILDAYAN.get() && st.fisId == null && zaman >= st.fisBekleme
                && finalUygun && r.nextFloat() < sans(0.04f, carpan)) {
            FisildayanYonetici.dogurFinal(p, level, r, st);
        }

        // 12) Kayıt notu: gece yere düşer, oyuncu hepsini bulana kadar
        if (gece && Config.KAYIT_NOTLARI.get() && !Notlar.hepsiBulundu(p)
                && r.nextFloat() < sans(0.012f, carpan)) {
            Notlar.spawn(p, level, r);
        }

        // 13) Jumpscare: yalnızca korku eşiği aşılınca ve bekleme dolunca
        long beklemeTick = Config.JUMPSCARE_BEKLEME_DK.get() * 1200L;
        if (gece && zaman - st.sonJumpscare > beklemeTick
                && k >= Config.JUMPSCARE_MIN_KORKU.get()
                && r.nextFloat() < sans(Config.JUMPSCARE_SANS.get().floatValue(), carpan)) {
            jumpscare(p, st, zaman);
        }

        // 14) Korku yüksekken kalp atışı
        if (k > 50f && r.nextFloat() < (k - 50f) / 200f) {
            p.playNotifySound(ModRegistry.KALP.get(), SoundSource.AMBIENT, 1.0f, 1.0f);
        }
    }

    /** Her tick çağrılır: yaklaşan adım dizisini ilerletir. */
    static void siraIsle(ServerPlayer p, ServerLevel level, PlayerState st) {
        if (st.adimKalan <= 0) return;
        long zaman = level.getGameTime();
        if (zaman < st.adimSonraki) return;

        RandomSource r = p.getRandom();
        st.adimKalan--;
        if (st.adimKalan > 0) {
            Net.ses(p, pick(r, ADIM), st.adimAci, st.adimMesafe, 1.0f, 0.85f + r.nextFloat() * 0.3f);
            st.adimMesafe -= 2.0f;
            st.adimSonraki = zaman + 14;
        } else {
            Net.ses(p, SoundEvents.WOODEN_DOOR_CLOSE, st.adimAci, 3.0f, 1.2f, 0.9f);
        }
    }

    /** Gerçek jumpscare: görüntü + ses, ardından korku düşer ve rahatlama başlar. */
    static void jumpscare(ServerPlayer p, PlayerState st, long zaman) {
        st.sonJumpscare = zaman;
        st.rahatlamaBitis = zaman + RAHATLAMA_TICK;
        st.korku = Math.max(0f, st.korku - RAHATLAMA_DUSUS);

        // Koruyucu haç varsa jumpscare engellenir (dayanıklılıktan düşer)
        ItemStack hac = HacItem.bul(p);
        if (hac != null) {
            HacItem.kullan(p, hac);
            Flawer.tepki(p, p.getRandom(), Flawer.HAC);
            return;
        }
        // Önce "ARKANDAYIM" satırı, ~1.5 saniye sonra jumpscare (KorkuModu tick'inde gösterilir)
        Flawer.jumpscareOncesi(p);
        st.bekleyenJumpscareTur = p.getRandom().nextInt(ClientJumpscare.TUR_SAYISI);
        st.bekleyenJumpscare = zaman + 30L;
    }

    private static void isikSondur(ServerPlayer p, ServerLevel level, RandomSource r) {
        BlockPos merkez = p.blockPosition();
        for (int i = 0; i < 80; i++) {
            BlockPos bp = merkez.offset(r.nextInt(21) - 10, r.nextInt(5) - 2, r.nextInt(21) - 10);
            BlockState s = level.getBlockState(bp);
            if (s.is(Blocks.TORCH) || s.is(Blocks.WALL_TORCH)) {
                level.destroyBlock(bp, true); // meşale düşer, oyuncu alabilir
                level.playSound(null, bp.getX() + 0.5, bp.getY() + 0.5, bp.getZ() + 0.5,
                        SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0f, 1.0f);
                return;
            }
        }
    }

    private static float sans(float taban, float carpan) {
        return Math.min(0.95f, taban * carpan);
    }

    private static <T> T pick(RandomSource r, T[] dizi) {
        return dizi[r.nextInt(dizi.length)];
    }
}
