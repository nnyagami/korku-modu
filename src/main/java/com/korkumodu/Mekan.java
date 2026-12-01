package com.korkumodu;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

/**
 * Mekanlar: oyuncu rastgele anlarda (uyanınca, mağarada, gezerken, jumpscare'den sonra)
 * Nether'daki devasa, kapalı bir odaya ışınlanır. Odalar Nether'de dikey olarak üst üste
 * dizilidir. Her odanın kenarları döngüseldir: duvara yaklaşınca karşı tarafa çıkarsın, bu
 * yüzden oda sonsuz gibi hissedilir. Her odada bir kayıt notu vardır; notu alınca oyuncu
 * uyanır ve eve (Overworld) döner. Altı kayıt bulununca son oda açılır: flawer ile yüzleşme.
 *
 * Dünya ışınlanması Nether'e geçiş olarak yapılır, bu yüzden istemci vanilla yükleme
 * ekranını gösterir. Odalar oyuncunun ilk ziyaretinde tick başına sınırlı blokla kademeli inşa
 * edilir; oyuncu hazır olana kadar Overworld'de kör edici bir bekleme yaşar.
 */
final class Mekan {

    /** Normal oda sayısı (her biri bir kayıt notu taşır). */
    static final int ODA_SAYISI = 6;
    /** Son oda kodu (odalardan sonra gelir). */
    static final int FINAL = 6;

    /** Normal odaların boyutu (yatay, kare) ve yüksekliği. Devasa. */
    static final int ODA_BOY = 49;
    static final int ODA_YUKSEK = 12;
    /** Son odanın boyutu ve yüksekliği. */
    static final int FINAL_BOY = 65;
    static final int FINAL_YUKSEK = 14;

    /** Odaların dikey aralığı ve ilk odanın zemin yüksekliği (Nether 0-127). */
    static final int KAT_ARA = 16;
    static final int KAT_TABAN = 4;

    /** Oyuncular arası yatay bölge aralığı ve konum. Her oyuncunun kendi bölgesi vardır. */
    static final int BOLGE_ARA = 100;
    static final int BOLGE_SAYISI = 100;
    static final int X_BASLA = -20000;
    static final int Z_BASLA = 20000;

    /** İki ziyaret arasında minimum bekleme (tick): 4 dakika. */
    static final long BEKLEME_TICK = 4L * 60L * 20L;
    /** Final flawer'ın yüzleşme beklemesi (tick): 10 saniye, kıpırdamadan bakar. */
    static final long DURMA_TICK = 10L * 20L;
    /** Her kontrolde (5 saniye) son odaya çağrılma ihtimali. */
    static final float FINAL_OLASILIK = 0.08f;
    /** Odalar hazır olmazsa bekleme bu süreden sonra iptal edilir (tick): 2 dakika. */
    static final long HAZIRLIK_ASIM = 120L * 20L;
    /** Tick başına en fazla inşa edilen blok sayısı. */
    static final int INSA_BUTCESI = 3000;

    private static final String ODA = "korkumodu_mekan";
    private static final String EV = "korkumodu_ev";
    private static final String CIKIS = "korkumodu_mekan_cikis";
    private static final String ZAMAN = "korkumodu_mekan_zaman";
    /** Normal bir odada bu süreden uzun kalan oyuncu güvenlik için eve döner (tick): 15 dakika. */
    static final long ODA_SURE_TICK = 15L * 60L * 20L;

    /** Hazır bölgeler (oyuncu UUID'leri). Bellekte tutulur; yeniden girişte yeniden kurulur. */
    private static final Set<UUID> HAZIR = new HashSet<>();
    /** Kuyruktaki işler: bu oyuncunun kaç odası kaldı. */
    private static final Map<UUID, Integer> BEKLEYEN = new HashMap<>();
    /** Sıradaki inşa işleri (tick başına bütçeyle). */
    private static final ArrayDeque<Insa> KUYRUK = new ArrayDeque<>();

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

    private static BlockPos odaKoku(ServerPlayer p, int oda) {
        int dilim = (int) Math.floorMod(p.getUUID().getLeastSignificantBits(), (long) BOLGE_SAYISI);
        return new BlockPos(X_BASLA + dilim * BOLGE_ARA, KAT_TABAN + oda * KAT_ARA, Z_BASLA);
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

    /**
     * Oyuncunun mekan oda kodu; hiç mekana girmemişse -1. getInt anahtar yoksa 0 döndürdüğü
     * için doğrudan getInt kullanılmaz: aksi halde herkes "odada" sayılır.
     */
    static int odaKodu(ServerPlayer p) {
        CompoundTag e = p.getPersistentData();
        return e.contains(ODA) ? e.getInt(ODA) : -1;
    }

    /** Oyuncu şu an bir mekanın içinde mi? */
    static boolean icinde(ServerPlayer p) {
        return odaKodu(p) != -1;
    }

    /** (px,pz) noktasından (hx,hz) noktasına bakan yönün yaw açısı (derece). */
    static float yon(double px, double pz, double hx, double hz) {
        return (float) Math.toDegrees(Math.atan2(-(hx - px), hz - pz));
    }

    // ---------------------------------------------------------------- inşa (kademeli)

    /** Bir odanın kademeli inşası: her tick sınırlı sayıda blok yerleştirir. */
    private static final class Insa {
        final ServerLevel level;
        final BlockPos o;
        final int oda;
        final UUID sahip;
        final int s;
        final int yk;
        final int toplam;
        final Palet pal;
        final RandomSource r;
        int i = 0;

        Insa(ServerLevel level, BlockPos o, int oda, UUID sahip) {
            this.level = level;
            this.o = o;
            this.oda = oda;
            this.sahip = sahip;
            this.s = boyut(oda);
            this.yk = yukseklik(oda);
            this.toplam = s * s * yk;
            this.pal = oda == FINAL ? FINAL_PALET : PALETLER[oda];
            this.r = RandomSource.create(o.asLong());
        }

        /** En fazla {@code limit} blok yerleştirir. Bitince true döner ve dekoru koyar. */
        boolean ilerle(int limit) {
            int katman = s * s;
            int n = 0;
            while (i < toplam && n < limit) {
                int y = i / katman;
                int rem = i % katman;
                int x = rem / s;
                int z = rem % s;
                i++;
                n++;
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
            if (i >= toplam) {
                dekor(level, o, oda);
                return true;
            }
            return false;
        }
    }

    private static void dekor(ServerLevel level, BlockPos o, int oda) {
        int s = boyut(oda);
        int yk = yukseklik(oda);
        BlockState fener = Blocks.SOUL_LANTERN.defaultBlockState()
                .setValue(BlockStateProperties.HANGING, true);
        int[] k = {2, s - 3};
        for (int x : k) {
            for (int z : k) {
                level.setBlock(o.offset(x, yk - 2, z), fener, 2);
            }
        }
        int c = s / 2;
        if (oda == 0) {
            doldur(level, o.offset(c - 2, 1, c - 2), o.offset(c + 2, 1, c + 2), Blocks.RED_CARPET.defaultBlockState());
        } else if (oda == 4) {
            doldur(level, o.offset(c - 4, 1, c - 4), o.offset(c + 4, 1, c + 4), Blocks.WATER.defaultBlockState());
        } else if (oda == FINAL) {
            doldur(level, o.offset(c - 2, 1, c - 2), o.offset(c + 2, 1, c + 2), Blocks.CRYING_OBSIDIAN.defaultBlockState());
        }
    }

    private static void doldur(ServerLevel level, BlockPos a, BlockPos b, BlockState durum) {
        for (BlockPos bp : BlockPos.betweenClosed(a, b)) {
            level.setBlock(bp, durum, 2);
        }
    }

    /** Oyuncunun bölgesi için tüm odaları kuyruğa koyar. */
    private static void kuyrugaAl(ServerPlayer p) {
        ServerLevel nether = p.getServer().getLevel(Level.NETHER);
        if (nether == null) return;
        UUID id = p.getUUID();
        for (int i = 0; i < ODA_SAYISI; i++) {
            KUYRUK.add(new Insa(nether, odaKoku(p, i), i, id));
        }
        KUYRUK.add(new Insa(nether, odaKoku(p, FINAL), FINAL, id));
        BEKLEYEN.put(id, ODA_SAYISI + 1);
    }

    /** Sunucu tick'inde: kuyruktaki inşa işlerini bütçe kadar ilerletir. */
    static void kuyrukIsle() {
        int butce = INSA_BUTCESI;
        while (butce > 0 && !KUYRUK.isEmpty()) {
            Insa j = KUYRUK.peek();
            int once = j.i;
            boolean bitti = j.ilerle(butce);
            butce -= Math.max(1, j.i - once);
            if (bitti) {
                KUYRUK.poll();
                int kalan = BEKLEYEN.getOrDefault(j.sahip, 1) - 1;
                if (kalan <= 0) {
                    BEKLEYEN.remove(j.sahip);
                    HAZIR.add(j.sahip);
                } else {
                    BEKLEYEN.put(j.sahip, kalan);
                }
            }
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

    // ---------------------------------------------------------------- giriş, döngü, çıkış

    /** Oyuncuyu Nether'deki odaya ışınlar (istemci yükleme ekranı gösterir). */
    private static void isinla(ServerPlayer p, PlayerState st, int oda) {
        ServerLevel nether = p.getServer().getLevel(Level.NETHER);
        if (nether == null) return;
        CompoundTag e = p.getPersistentData();
        if (odaKodu(p) == -1) {
            evKaydet(p);
        }
        e.putInt(ODA, oda);
        e.putLong(ZAMAN, nether.getGameTime());

        BlockPos o = odaKoku(p, oda);
        yukle(nether, o, oda);
        odaBosalt(nether, o, oda);
        RandomSource r = p.getRandom();
        int s = boyut(oda);
        int c = s / 2;

        if (oda == FINAL) {
            // Final yaratık 14 blok ötede doğar: yüzleşme görülebilir mesafede olsun
            double px = o.getX() + c + 0.5;
            double pz = o.getZ() + s - 10.5;
            double fx = px;
            double fz = pz - 14.0;
            bakanlar(nether, o, oda, r);
            p.teleportTo(nether, px, o.getY() + 1, pz, yon(px, pz, fx, fz), 0f);
            FisildayanYonetici.dogurFinalAt(p, nether, fx, o.getY() + 1, fz, st);
            return;
        }

        double nx = o.getX() + c + 0.5;
        double nz = o.getZ() + c + 0.5;
        Notlar.yerlestir(nether, nx, o.getY() + 2.0, nz, oda);
        bakanlar(nether, o, oda, r);
        double px = o.getX() + 4.5;
        double pz = o.getZ() + 4.5;
        p.teleportTo(nether, px, o.getY() + 1, pz, yon(px, pz, nx, nz), 0f);
    }

    /** Odanın kapsadığı chunk'ları yükler; entity işlemleri yüklenmemiş alana denk gelmesin. */
    private static void yukle(ServerLevel level, BlockPos o, int oda) {
        int s = boyut(oda);
        int cx0 = o.getX() >> 4;
        int cx1 = (o.getX() + s) >> 4;
        int cz0 = o.getZ() >> 4;
        int cz1 = (o.getZ() + s) >> 4;
        for (int cx = cx0; cx <= cx1; cx++) {
            for (int cz = cz0; cz <= cz1; cz++) {
                level.getChunk(cx, cz);
            }
        }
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

    /** Odadaki yaratıkları siler: oda kapalı ve güvenli kalsın (Fısıldayan, kırkayak, Bakan hariç). */
    private static void temizle(ServerLevel level, BlockPos o, int oda) {
        for (Mob m : level.getEntitiesOfClass(Mob.class, kutu(o, oda))) {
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

    /**
     * Döngüsel kenarlar: oda içinde duvara yaklaşan oyuncu karşı tarafa çıkar.
     * Her tick çağrılır; yalnızca normal odalarda (son oda hariç) çalışır.
     */
    static void dongu(ServerPlayer p) {
        int oda = odaKodu(p);
        if (oda == -1 || oda == FINAL) return;
        if (p.serverLevel().dimension() != Level.NETHER) return;
        BlockPos o = odaKoku(p, oda);
        int s = boyut(oda);
        int span = s - 4;
        double minK = o.getX() + 1.5;
        double maxK = o.getX() + s - 1.5;
        double minZ = o.getZ() + 1.5;
        double maxZ = o.getZ() + s - 1.5;
        double x = p.getX();
        double z = p.getZ();
        double nx = x;
        double nz = z;
        if (x < minK) nx = x + span; else if (x > maxK) nx = x - span;
        if (z < minZ) nz = z + span; else if (z > maxZ) nz = z - span;
        if (nx != x || nz != z) {
            p.teleportTo(p.serverLevel(), nx, p.getY(), nz, p.getYRot(), p.getXRot());
        }
    }

    /** Oyuncuyu odadan çıkarıp eve (ziyaret öncesi konuma) döndürür. */
    static void cikar(ServerPlayer p) {
        CompoundTag e = p.getPersistentData();
        int oda = odaKodu(p);
        if (oda == -1) return;
        ServerLevel nether = p.getServer().getLevel(Level.NETHER);
        if (nether != null) odaBosalt(nether, odaKoku(p, oda), oda);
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
        if (odaKodu(p) == -1) return;
        p.getPersistentData().putInt(ODA, -1);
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
        if (icinde(p) || st.bekleyenOda != -1) return;

        RandomSource r = p.getRandom();
        long zaman = level.getGameTime();
        if (zaman < st.mekanBekleme) {
            st.uyandi = false;
            st.jumpscareSonrasi = false;
            return;
        }

        if (Notlar.hepsiBulundu(p)) {
            if (!Flawer.yenildi(p) && r.nextFloat() < FINAL_OLASILIK) {
                baslat(p, st, FINAL, zaman);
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
        baslat(p, st, bos.get(r.nextInt(bos.size())), zaman);
    }

    /** Ziyareti başlatır. Bölge hazır değilse önce inşa kuyruğa girer; oyuncu kör edici bekleme yaşar. */
    private static void baslat(ServerPlayer p, PlayerState st, int oda, long zaman) {
        st.mekanBekleme = zaman + BEKLEME_TICK;
        tehditTemizle(p.serverLevel(), st);
        if (HAZIR.contains(p.getUUID())) {
            isinla(p, st, oda);
            return;
        }
        if (!BEKLEYEN.containsKey(p.getUUID())) {
            kuyrugaAl(p);
        }
        st.bekleyenOda = oda;
        st.bekleyenZaman = zaman;
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200, 0, false, false));
    }

    /** Bekleyen ziyaret: bölge hazır olunca oyuncuyu ışınlar. Çok uzun sürerse iptal eder. */
    static void bekleyenKontrol(ServerPlayer p, PlayerState st) {
        if (st.bekleyenOda == -1) return;
        if (HAZIR.contains(p.getUUID())) {
            int oda = st.bekleyenOda;
            st.bekleyenOda = -1;
            isinla(p, st, oda);
            return;
        }
        if (p.serverLevel().getGameTime() - st.bekleyenZaman > HAZIRLIK_ASIM) {
            st.bekleyenOda = -1;
        }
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

    /**
     * Final odada yaratık yoksa ve flawer yenilmediyse yeniden doğurur. Böylece oyuncu
     * hiçbir çıkış olmadan kilitli kalmaz.
     */
    static void finalKontrol(ServerPlayer p, PlayerState st) {
        if (odaKodu(p) != FINAL || st.fisId != null || Flawer.yenildi(p)) return;
        ServerLevel nether = p.getServer().getLevel(Level.NETHER);
        if (nether == null) return;
        BlockPos o = odaKoku(p, FINAL);
        int c = boyut(FINAL) / 2;
        double px = o.getX() + c + 0.5;
        double fz = o.getZ() + boyut(FINAL) - 10.5 - 14.0;
        FisildayanYonetici.dogurFinalAt(p, nether, px, o.getY() + 1, fz, st);
    }

    /** Her 5 saniyede: mekanın içindeyse yaratıkları temizler ve oda ambiyansını çalar. */
    static void tick(ServerPlayer p, ServerLevel level) {
        int oda = odaKodu(p);
        if (oda == -1) return;
        // Güvenlik: normal odada çok uzun kalan oyuncu kilitli kalmasın, eve döner
        long giris = p.getPersistentData().getLong(ZAMAN);
        if (oda != FINAL && level.getGameTime() - giris > ODA_SURE_TICK) {
            cikar(p);
            return;
        }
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
