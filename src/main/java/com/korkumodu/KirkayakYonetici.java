package com.korkumodu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Kırkayak davranışı (sadece karanlık mağaralarda):
 * - Doğma: oyuncunun 14-22 blok ötesinde, bakış alanının dışında, zemine oturarak.
 * - Bakılmadığında oyuncuya yaklaşır ve arada bir tık sesi çıkarır.
 * - Oyuncu ona bakınca olduğu yerde donar.
 * - Yakınına (3 blok) gelince oyuncuya saldırır: her 1.5 saniyede bir hasar (haç engeller).
 * - 90 saniye sonra kendiliğinden gider; her doğuştan sonra 20 dakika bekleme.
 */
final class KirkayakYonetici {

    /** Bir kırkayağın en uzun ömrü (tick): 90 saniye. */
    static final long OMUR_TICK = 90L * 20L;
    /** İki kırkayak arasında minimum bekleme (tick): 20 dakika. */
    static final long BEKLEME_TICK = 20L * 60L * 20L;
    /** Bakış yönü ile kırkayak yönü arasındaki en küçük uyum (cos): ~53 derece. */
    static final double GORUS_ESIGI = 0.6;
    /** Bu mesafeden uzaktaki kırkayağa bakılmış sayılmaz. */
    static final double GORUNME_MESAFE = 40.0;
    /** Bu mesafeye gelince oyuncuya saldırır. */
    static final double SALDIRI_MESAFE = 3.0;
    /** İki saldırı arasındaki süre (tick): 1.5 saniye. */
    static final long SALDIRI_ARALIK = 30L;
    /** Bu mesafeden uzaklaşırsa kendiliğinden kaldırılır. */
    static final double IPTAL_MESAFE = 48.0;
    /** Tık sesi aralığı (tick). Yönet her 5 tickte çağrıldığı için 40 = 2 saniye. */
    static final int SES_ARALIK = 40;

    private KirkayakYonetici() {}

    /** Her 5 saniyede bir çağrılır. Oyuncu karanlık bir mağaradaysa nadiren kırkayak doğurur. */
    static void dene(ServerPlayer p, ServerLevel level, RandomSource r, PlayerState st) {
        if (!Config.KIRKAYAK.get()) return;
        if (p.isCreative() || p.isSpectator()) return;
        if (level.getDifficulty() == Difficulty.PEACEFUL) return;
        if (st.kirkId != null) return;

        long zaman = level.getGameTime();
        if (zaman < st.kirkBekleme) return;

        // Sadece yer altı ve karanlık: gökyüzü görünmez, ışık çok düşük
        if (p.getY() > 50 || level.canSeeSky(p.blockPosition())) return;
        if (level.getMaxLocalRawBrightness(p.blockPosition()) > 3) return;

        // 5 saniyede %0.8 ihtimal: ortalama yaklaşık 10 dakika karanlık mağarada
        if (r.nextFloat() > 0.008f) return;

        for (int deneme = 0; deneme < 6; deneme++) {
            double aci = r.nextDouble() * Math.PI * 2.0;
            double mesafe = 14.0 + r.nextDouble() * 8.0;
            double x = p.getX() + Math.cos(aci) * mesafe;
            double z = p.getZ() + Math.sin(aci) * mesafe;

            // Oyuncunun bakış alanında doğmasın
            Vec3 yon = new Vec3(Math.cos(aci), 0.0, Math.sin(aci));
            if (p.getViewVector(1.0f).dot(yon) > 0.2) continue;

            BlockPos bp = BlockPos.containing(x, p.getY(), z);
            if (!level.hasChunkAt(bp)) return;

            int y = zeminYukseklik(level, bp, p.getY());
            if (y == Integer.MIN_VALUE) continue;

            Kirkayak k = ModRegistry.KIRKAYAK.get().create(level);
            if (k == null) return;
            k.moveTo(x, y, z, p.getYRot(), 0.0f);
            k.setHealth(k.getMaxHealth());
            k.setPersistenceRequired();
            level.addFreshEntity(k);

            st.kirkId = k.getUUID();
            st.kirkSure = zaman;
            st.kirkBekleme = zaman + BEKLEME_TICK;
            st.kirkSes = 0;
            st.kirkSaldiri = 0L;
            return;
        }
    }

    /** Verilen sütunda, katı bir zeminin üstünde iki blok boş alan arar. Bulamazsa MIN_VALUE. */
    private static int zeminYukseklik(ServerLevel level, BlockPos bp, double referansY) {
        int taban = (int) Math.floor(referansY);
        for (int dy = 3; dy >= -5; dy--) {
            BlockPos zemin = new BlockPos(bp.getX(), taban + dy, bp.getZ());
            BlockState s = level.getBlockState(zemin);
            BlockPos ust = zemin.above();
            if (s.isFaceSturdy(level, zemin, Direction.UP)
                    && level.getBlockState(ust).isAir()
                    && level.getBlockState(ust.above()).isAir()) {
                return ust.getY();
            }
        }
        return Integer.MIN_VALUE;
    }

    /** Her 5 tickte bir çağrılır: kırkayağı hareket ettirir, sesini çalar, saldırır veya kaldırır. */
    static void yonet(ServerPlayer p, ServerLevel level, PlayerState st) {
        Entity e = level.getEntity(st.kirkId);
        if (!(e instanceof Kirkayak k) || !k.isAlive()) {
            st.kirkId = null;
            return;
        }

        long zaman = level.getGameTime();
        if (!Config.KIRKAYAK.get() || p.isCreative() || p.isSpectator() || zaman - st.kirkSure > OMUR_TICK) {
            kaldir(k, st);
            return;
        }

        Vec3 govde = k.position().add(0.0, k.getBbHeight() * 0.5, 0.0);
        Vec3 fark = govde.subtract(p.getEyePosition());
        double mesafe = fark.length();
        if (mesafe > IPTAL_MESAFE) {
            kaldir(k, st);
            return;
        }

        // Tık sesi: gerilim sürsün diye yakınken çalar
        st.kirkSes += 5;
        if (st.kirkSes >= SES_ARALIK) {
            st.kirkSes = 0;
            Net.sesKonum(p, ModRegistry.KIRK_TIK.get(), k.getX(), k.getZ(), 0.7f,
                    0.9f + p.getRandom().nextFloat() * 0.2f);
        }

        // Yakınına gelince saldırır (bakılıyor olsa bile)
        if (mesafe < SALDIRI_MESAFE) {
            k.getNavigation().stop();
            if (zaman >= st.kirkSaldiri) {
                st.kirkSaldiri = zaman + SALDIRI_ARALIK;
                saldiri(p, level, k);
            }
            return;
        }

        // Ona bakılıyorsa olduğu yerde donar
        if (bakiliyor(p, level, k, fark, mesafe)) {
            k.getNavigation().stop();
            return;
        }

        // Bakılmıyor: oyuncuya doğru süzül
        k.getNavigation().moveTo(p.getX(), p.getY(), p.getZ(), 0.5);
    }

    /** Oyuncuya vurur. Koruyucu haç varsa hasarı engeller ve haç dayanıklılığından düşer. */
    private static void saldiri(ServerPlayer p, ServerLevel level, Kirkayak k) {
        ItemStack hac = HacItem.bul(p);
        if (hac != null) {
            HacItem.kullan(p, hac);
            return;
        }
        p.hurt(level.damageSources().mobAttack(k), Config.KIRKAYAK_HASAR.get().floatValue());
    }

    /** Oyuncunun bakış yönünde ve duvar arkasında değilse kırkayağa bakılıyor sayılır. */
    private static boolean bakiliyor(ServerPlayer p, ServerLevel level, Kirkayak k, Vec3 fark, double mesafe) {
        if (mesafe > GORUNME_MESAFE) return false;
        if (mesafe < 1e-4) return true;
        Vec3 bak = p.getViewVector(1.0f);
        if (bak.dot(fark.scale(1.0 / mesafe)) < GORUS_ESIGI) return false;
        Vec3 hedef = k.position().add(0.0, k.getBbHeight() * 0.5, 0.0);
        HitResult sonuc = level.clip(new ClipContext(p.getEyePosition(), hedef,
                ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
        return sonuc.getType() == HitResult.Type.MISS;
    }

    private static void kaldir(Kirkayak k, PlayerState st) {
        k.discard();
        st.kirkId = null;
    }
}
