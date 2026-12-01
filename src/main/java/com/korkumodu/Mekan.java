package com.korkumodu;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Mekanlar: oyuncu rastgele anlarda (uyanınca, mağarada, gezerken, jumpscare'den sonra)
 * dünyanın dışındaki tamamen kapalı bir odaya ışınlanır. Kapı yoktur; her odada bir kayıt
 * notu bulunur. Notu alınca oyuncu uyanır ve eve döner. Altı kayıt bulununca son oda açılır:
 * flawer ile gerilimli yüzleşme.
 *
 * Her oyuncunun kendi bölgesi vardır (UUID'den seçilen bir dilim); odalar ilk ziyarette
 * inşa edilir ve kalıcı verilerde işaretlenir.
 */
final class Mekan {

    /** Normal oda sayısı (her biri bir kayıt notu taşır). */
    static final int ODA_SAYISI = 6;
    /** Son oda kodu (odalardan sonra gelir). */
    static final int FINAL = 6;

    static final int ODA_BOY = 17;
    static final int ODA_YUKSEK = 7;
    static final int FINAL_BOY = 25;
    static final int FINAL_YUKSEK = 9;
    /** Odalar arası mesafe (blok, x ekseninde). */
    static final int ODA_ARA = 40;

    static final int ZEMIN_Y = 100;
    static final int X_BASLA = -20000;
    static final int Z_BASLA = 20000;
    static final int BOLGE_ARA = 300;
    static final int BOLGE_SAYISI = 100;

    /** İki ziyaret arasında minimum bekleme (tick): 4 dakika. */
    static final long BEKLEME_TICK = 4L * 60L * 20L;
    /** Final flawer'ın yüzleşme beklemesi (tick): 10 saniye, kıpırdamadan bakar. */
    static final long DURMA_TICK = 10L * 20L;
    /** Her kontrolde (5 saniye) son odaya çağrılma ihtimali. */
    static final float FINAL_OLASILIK = 0.08f;

    private static final String ODA = "korkumodu_mekan";
    private static final String INSA = "korkumodu_mekan_insa";
    private static final String EV = "korkumodu_ev";
    private static final String CIKIS = "korkumodu_mekan_cikis";

    private Mekan() {}

    /** Bir odanın yapı malzemeleri. */
    private static final class Palet {
        final Block[] duvar;
        final Block zemin;
        final Block tavan;

        Palet(Block[] duvar, Block zemin, Block tavan) {
            this.duvar = duvar;
            this.zemin = zemin;
            this.tavan = tavan;
        }
    }

    /** 0 yatak odası, 1 mağara, 2 koridor, 3 komşu evi, 4 kuyu odası, 5 ayna odası. */
    private static final Palet[] PALETLER = {
        new Palet(new Block[] {Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_PLANKS},
                Blocks.DARK_OAK_PLANKS, Blocks.SPRUCE_PLANKS),
        new Palet(new Block[] {Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE, Blocks.TUFF},
                Blocks.COBBLED_DEEPSLATE, Blocks.DEEPSLATE),
        new Palet(new Block[] {Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE},
                Blocks.POLISHED_ANDESITE, Blocks.WHITE_CONCRETE),
        new Palet(new Block[] {Blocks.OAK_PLANKS, Blocks.OAK_PLANKS, Blocks.BLACK_STAINED_GLASS},
                Blocks.OAK_PLANKS, Blocks.OAK_PLANKS),
        new Palet(new Block[] {Blocks.BLACKSTONE, Blocks.POLISHED_BLACKSTONE},
                Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.BLACKSTONE),
        new Palet(new Block[] {Blocks.CALCITE, Blocks.WHITE_CONCRETE},
                Blocks.POLISHED_DIORITE, Blocks.CALCITE)
    };

    private static final Palet FINAL_PALET = new Palet(
            new Block[] {Blocks.BLACKSTONE, Blocks.POLISHED_BLACKSTONE_BRICKS},
            Blocks.BLACKSTONE, Blocks.DEEPSLATE);

    // ---------------------------------------------------------------- konum

    private static BlockPos bolge(ServerPlayer p) {
        int dilim = (int) Math.floorMod(p.getUUID().getLeastSignificantBits(), (long) BOLGE_SAYISI);
        return new BlockPos(X_BASLA + dilim * BOLGE_ARA, ZEMIN_Y, Z_BASLA);
    }

    private static BlockPos odaKoku(ServerPlayer p, int oda) {
        return bolge(p).offset(oda * ODA_ARA, 0, 0);
    }

    private static int boyut(int oda) {
        return oda == FINAL ? FINAL_BOY : ODA_BOY;
    }

    private static int yukseklik(int oda) {
        return oda == FINAL ? FINAL_YUKSEK : ODA_YUKSEK;
    }

    private static AABB kutu(BlockPos o, int oda) {
        int s = boyut(oda);
        int y = yukseklik(oda);
        return new AABB(o.getX(), o.getY(), o.getZ(), o.getX() + s, o.getY() + y, o.getZ() + s);
    }

    /** Oyuncu şu an bir mekanın içinde mi? */
    static boolean icinde(ServerPlayer p) {
        return p.getPersistentData().getInt(ODA) != -1;
    }

    /** Bakış yönü (yaw) hesabı: (px,pz) noktasından (hx,hz) noktasına bakan oyuncu. */
    static float yon(double px, double pz, double hx, double hz) {
        return (float) Math.toDegrees(Math.atan2(-(hx - px), hz - pz));
    }

    // ---------------------------------------------------------------- inşa

    /** Bir odayı kapalı bir kutu olarak kurar: zemin, tavan, duvarlar; içi hava. */
    private static void insa(ServerLevel level, BlockPos o, int oda) {
        boolean fin = oda == FINAL;
        int s = boyut(oda);
        int yk = yukseklik(oda);
        Palet pal = fin ? FINAL_PALET : PALETLER[oda];
        RandomSource r = RandomSource.create(o.asLong());

        for (int x = 0; x < s; x++) {
            for (int y = 0; y < yk; y++) {
                for (int z = 0; z < s; z++) {
                    boolean kenar = x == 0 || x == s - 1 || z == 0 || z == s - 1;
                    BlockState durum;
                    if (y == 0) {
                        durum = pal.zemin.defaultBlockState();
                    } else if (y == yk - 1) {
                        durum = pal.tavan.defaultBlockState();
                    } else if (kenar) {
                        durum = pick(r, pal.duvar).defaultBlockState();
                    } else {
                        durum = Blocks.AIR.defaultBlockState();
                    }
                    level.setBlock(o.offset(x, y, z), durum, 2);
                }
            }
        }
        dekor(level, o, oda);
    }

    private static void dekor(ServerLevel level, BlockPos o, int oda) {
        int s = boyut(oda);
        int c = s / 2;
        if (oda == 0) {
            doldur(level, o.offset(c - 1, 1, c - 1), o.offset(c + 1, 1, c + 1), Blocks.RED_CARPET.defaultBlockState());
        } else if (oda == 4) {
            doldur(level, o.offset(c - 2, 1, c - 2), o.offset(c + 2, 1, c + 2), Blocks.WATER.defaultBlockState());
        } else if (oda == FINAL) {
            doldur(level, o.offset(c - 1, 1, c - 1), o.offset(c + 1, 1, c + 1), Blocks.CRYING_OBSIDIAN.defaultBlockState());
        }
    }

    private static void doldur(ServerLevel level, BlockPos a, BlockPos b, BlockState durum) {
        for (BlockPos bp : BlockPos.betweenClosed(a, b)) {
            level.setBlock(bp, durum, 2);
        }
    }

    /** Odaya bembeyaz Bakan'lar koyar. Son odada dört köşede, normal odalarda rastgele. */
    private static void bakanlar(ServerLevel level, BlockPos o, int oda, RandomSource r) {
        int s = boyut(oda);
        List<int[]> yerler = new ArrayList<>();
        if (oda == FINAL) {
            yerler.add(new int[] {3, 3});
            yerler.add(new int[] {s - 4, 3});
            yerler.add(new int[] {3, s - 4});
            yerler.add(new int[] {s - 4, s - 4});
        } else {
            if (r.nextFloat() < 0.3f) return;
            int adet = 1 + r.nextInt(3);
            for (int i = 0; i < adet; i++) {
                yerler.add(new int[] {5 + r.nextInt(s - 10), 5 + r.nextInt(s - 10)});
            }
        }
        for (int[] y : yerler) {
            Bakan b = ModRegistry.BAKAN.get().create(level);
            if (b == null) return;
            b.moveTo(o.getX() + y[0] + 0.5, o.getY() + 1, o.getZ() + y[1] + 0.5, r.nextFloat() * 360f, 0f);
            b.setNoAi(true);
            b.setPersistenceRequired();
            level.addFreshEntity(b);
        }
    }

    // ---------------------------------------------------------------- giriş ve çıkış

    /** Oyuncuyu bir odaya ışınlar. Son oda ise flawer yüzleşmesini başlatır. */
    private static void isinla(ServerPlayer p, ServerLevel level, PlayerState st, int oda) {
        CompoundTag e = p.getPersistentData();
        if (!e.getBoolean(INSA)) {
            for (int i = 0; i < ODA_SAYISI; i++) {
                insa(level, odaKoku(p, i), i);
            }
            insa(level, odaKoku(p, FINAL), FINAL);
            e.putBoolean(INSA, true);
        }
        if (e.getInt(ODA) == -1) {
            evKaydet(p);
        }
        e.putInt(ODA, oda);

        BlockPos o = odaKoku(p, oda);
        odaBosalt(level, o, oda);
        RandomSource r = p.getRandom();
        int c = boyut(oda) / 2;

        if (oda == FINAL) {
            double px = o.getX() + c + 0.5;
            double pz = o.getZ() + 20.5;
            double fx = o.getX() + c + 0.5;
            double fz = o.getZ() + 4.5;
            bakanlar(level, o, oda, r);
            p.teleportTo(level, px, o.getY() + 1, pz, yon(px, pz, fx, fz), 0f);
            FisildayanYonetici.dogurFinalAt(p, level, fx, o.getY() + 1, fz, st);
            return;
        }

        double nx = o.getX() + c + 0.5;
        double nz = o.getZ() + c + 0.5;
        Notlar.yerlestir(level, nx, o.getY() + 2.0, nz, oda);
        bakanlar(level, o, oda, r);
        double px = o.getX() + 4.5;
        double pz = o.getZ() + 4.5;
        p.teleportTo(level, px, o.getY() + 1, pz, yon(px, pz, nx, nz), 0f);
    }

    /** Eski Bakan'ları ve eşyaları temizler (oda her girişte taze hazırlanır). */
    private static void odaBosalt(ServerLevel level, BlockPos o, int oda) {
        AABB k = kutu(o, oda);
        for (Bakan b : level.getEntitiesOfClass(Bakan.class, k)) {
            b.discard();
        }
        for (ItemEntity it : level.getEntitiesOfClass(ItemEntity.class, k)) {
            it.discard();
        }
    }

    /** Odadaki düşman yaratıkları siler: oda kapalı ve güvenli kalsın. */
    private static void temizle(ServerLevel level, BlockPos o, int oda) {
        for (Monster m : level.getEntitiesOfClass(Monster.class, kutu(o, oda))) {
            if (m instanceof Fisildayan || m instanceof Kirkayak || m instanceof Bakan) continue;
            m.discard();
        }
    }

    private static void evKaydet(ServerPlayer p) {
        CompoundTag e = p.getPersistentData();
        e.putDouble(EV + "_x", p.getX());
        e.putDouble(EV + "_y", p.getY());
        e.putDouble(EV + "_z", p.getZ());
        e.putFloat(EV + "_yaw", p.getYRot());
        e.putFloat(EV + "_pitch", p.getXRot());
    }

    /** Oyuncuyu odadan çıkarıp eve (ziyaret öncesi konuma) döndürür. */
    static void cikar(ServerPlayer p) {
        CompoundTag e = p.getPersistentData();
        int oda = e.getInt(ODA);
        if (oda == -1) return;
        odaBosalt(p.serverLevel(), odaKoku(p, oda), oda);
        e.putInt(ODA, -1);
        ServerLevel ov = p.getServer().overworld();
        if (e.contains(EV + "_x")) {
            p.teleportTo(ov, e.getDouble(EV + "_x"), e.getDouble(EV + "_y"), e.getDouble(EV + "_z"),
                    e.getFloat(EV + "_yaw"), e.getFloat(EV + "_pitch"));
        }
    }

    /** Not alındığında çıkışı bir sonraki tick'te yapmak için işaretler (olay içinde ışınlanmamak için). */
    static void cikisIste(ServerPlayer p) {
        p.getPersistentData().putBoolean(CIKIS, true);
    }

    /** Her tick: bekleyen çıkış isteği varsa yerine getirir. */
    static void cikisKontrol(ServerPlayer p) {
        CompoundTag e = p.getPersistentData();
        if (!e.getBoolean(CIKIS)) return;
        e.putBoolean(CIKIS, false);
        cikar(p);
    }

    /** Oyuncu bir mekanda ölürse: mekan durumu sıfırlanır, final yaratığı silinir. */
    static void olumde(ServerPlayer p, PlayerState st) {
        CompoundTag e = p.getPersistentData();
        if (e.getInt(ODA) == -1) return;
        e.putInt(ODA, -1);
        if (st != null && st.fisId != null) {
            discardId(p.serverLevel(), st.fisId);
            st.fisId = null;
        }
    }

    // ---------------------------------------------------------------- tetikleme

    /**
     * Her 5 saniyede bir: oyuncu bir mekanda değilse, tetikleyicilerden birine göre
     * (uyanma, mağara, gezinme, jumpscare sonrası) bir odaya ışınlanabilir.
     */
    static void dene(ServerPlayer p, ServerLevel level, PlayerState st, boolean gece) {
        if (!Config.MEKANLAR.get() || !Config.KAYIT_NOTLARI.get()) return;
        if (level.dimension() != Level.OVERWORLD || p.isCreative() || p.isSpectator()) return;
        if (icinde(p)) return;

        RandomSource r = p.getRandom();
        long zaman = level.getGameTime();
        if (zaman < st.mekanBekleme) {
            st.uyandi = false;
            st.jumpscareSonrasi = false;
            return;
        }

        if (Notlar.hepsiBulundu(p)) {
            if (!Flawer.yenildi(p) && r.nextFloat() < FINAL_OLASILIK) {
                baslat(p, level, st, FINAL, zaman);
            }
            return;
        }

        boolean tetik = false;
        if (st.uyandi) {
            st.uyandi = false;
            if (r.nextFloat() < 0.5f) tetik = true;
        }
        if (st.jumpscareSonrasi) {
            st.jumpscareSonrasi = false;
            if (r.nextFloat() < 0.35f) tetik = true;
        }
        if (p.getY() < 50 && level.getMaxLocalRawBrightness(p.blockPosition()) < 4 && r.nextFloat() < 0.04f) {
            tetik = true;
        }
        if (gece && r.nextFloat() < 0.01f) {
            tetik = true;
        }
        if (!tetik) return;

        List<Integer> bos = new ArrayList<>();
        for (int i = 0; i < ODA_SAYISI; i++) {
            if ((Notlar.bulunan(p) & (1 << i)) == 0) bos.add(i);
        }
        if (bos.isEmpty()) return;
        baslat(p, level, st, bos.get(r.nextInt(bos.size())), zaman);
    }

    private static void baslat(ServerPlayer p, ServerLevel level, PlayerState st, int oda, long zaman) {
        st.mekanBekleme = zaman + BEKLEME_TICK;
        tehditTemizle(level, st);
        isinla(p, level, st, oda);
    }

    /** Oyuncu odaya girerken açık tehditleri (gözetleyici, fısıldayan, kırkayak) kaldırır. */
    private static void tehditTemizle(ServerLevel level, PlayerState st) {
        discardId(level, st.golgeId);
        st.golgeId = null;
        discardId(level, st.fisId);
        st.fisId = null;
        discardId(level, st.kirkId);
        st.kirkId = null;
    }

    private static void discardId(ServerLevel level, UUID id) {
        if (id == null) return;
        Entity e = level.getEntity(id);
        if (e != null) e.discard();
    }

    /** Her 5 saniyede: mekanın içindeyse düşmanları temizler ve oda ambiyansını çalar. */
    static void tick(ServerPlayer p, ServerLevel level) {
        int oda = p.getPersistentData().getInt(ODA);
        if (oda == -1) return;
        temizle(level, odaKoku(p, oda), oda);

        RandomSource r = p.getRandom();
        if (r.nextFloat() < 0.45f) {
            SoundEvent[] s = sesler(oda);
            Net.ses(p, s[r.nextInt(s.length)], r.nextInt(361) - 180, 3 + r.nextInt(4),
                    1.0f, 0.7f + r.nextFloat() * 0.6f);
        }
    }

    /** Her odanın kendine özgü ambiyans sesleri. */
    private static SoundEvent[] sesler(int oda) {
        switch (oda) {
            case 0:
                return new SoundEvent[] {ModRegistry.KAPI_GICIRTI.get(), ModRegistry.NEFES_YAKIN.get(),
                    ModRegistry.KULAK_CINLAMASI.get(), ModRegistry.UZAK_KIKIRTI.get(), ModRegistry.KAPI_VURUS.get()};
            case 1:
                return new SoundEvent[] {ModRegistry.TAS_DUSME.get(), ModRegistry.RUZGAR.get(),
                    ModRegistry.ZINCIR.get(), ModRegistry.KEMIK_CITIRTI.get(), ModRegistry.UGULTU.get()};
            case 2:
                return new SoundEvent[] {ModRegistry.AYAK_MERDIVEN.get(), ModRegistry.KAPI_KILIT.get(),
                    ModRegistry.PIYANO_UZAK.get(), ModRegistry.KAPI_VURUS.get()};
            case 3:
                return new SoundEvent[] {ModRegistry.STATIK_RADYO.get(), ModRegistry.KAPI_GICIRTI.get(),
                    ModRegistry.UZAK_KIKIRTI.get(), ModRegistry.AYAK_MERDIVEN.get()};
            case 4:
                return new SoundEvent[] {ModRegistry.TAS_DUSME.get(), ModRegistry.RUZGAR.get(),
                    ModRegistry.NEFES_YAKIN.get(), ModRegistry.KULAK_CINLAMASI.get()};
            case 5:
                return new SoundEvent[] {ModRegistry.PIYANO_UZAK.get(), ModRegistry.KULAK_CINLAMASI.get(),
                    ModRegistry.NEFES_YAKIN.get(), ModRegistry.STATIK_RADYO.get()};
            default:
                return new SoundEvent[] {ModRegistry.STATIK_RADYO.get(), ModRegistry.NEFES_YAKIN.get(),
                    ModRegistry.KULAK_CINLAMASI.get(), ModRegistry.KAPI_VURUS.get(), ModRegistry.PIYANO_UZAK.get()};
        }
    }

    private static <T> T pick(RandomSource r, T[] dizi) {
        return dizi[r.nextInt(dizi.length)];
    }
}
