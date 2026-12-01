package com.korkumodu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Kırkayak davranışı (sadece karanlık mağaralarda):
 * - Doğma: oyuncunun 14-22 blok ötesinde, bakış alanının dışında, zemine oturarak.
 * - Bakılmadığında oyuncuya yaklaşır ve arada bir tık sesi çıkarır.
 * - Oyuncu ona bakınca olduğu yerde donar (hareket ve sesler durur).
 * - Bakılmadan yakına (2.5 blok) gelirse fısıltıyla kaybolur, korkuyu biraz artırır.
 * - Zarar vermez. 90 saniye sonra kendiliğinden gider; her doğuştan sonra 20 dakika bekleme.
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
    /** Bakılmadan bu mesafeye gelirse kaybolur. */
    static final double YOK_OLMA_MESAFE = 2.5;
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
            k.setPersistenceRequired();
            level.addFreshEntity(k);

            st.kirkId = k.getUUID();
            st.kirkSure = zaman;
            st.kirkBekleme = zaman + BEKLEME_TICK;
            st.kirkSes = 0;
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

    /** Her 5 tickte bir çağrılır: kırkayağı hareket ettirir, sesini çalar veya kaldırır. */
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

        // Tık sesi: bakılsa da bakılmasa da gerilim sürsün diye yakınken çalar
        st.kirkSes += 5;
        if (st.kirkSes >= SES_ARALIK) {
            st.kirkSes = 0;
            sesCal(p, k, p.getRandom());
        }

        // Ona bakılıyorsa olduğu yerde donar
        if (bakiliyor(p, level, k, fark, mesafe)) {
            k.getNavigation().stop();
            return;
        }

        // Bakılmadan yanına geldiyse fısıltıyla kaybolur
        if (mesafe < YOK_OLMA_MESAFE) {
            kaybol(p, st, k);
            return;
        }

        // Bakılmıyor: oyuncuya doğru süzül
        k.getNavigation().moveTo(p.getX(), p.getY(), p.getZ(), 0.5);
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

    /** Kırkayağın oyuncuya göre konumunu hesaplayıp sadece o oyuncuya ses çalar. */
    private static void sesCal(ServerPlayer p, Kirkayak k, RandomSource r) {
        double dx = k.getX() - p.getX();
        double dz = k.getZ() - p.getZ();
        double m = Math.sqrt(dx * dx + dz * dz);
        if (m < 0.5 || m > 24.0) return;
        // ClientSound: x = px - sin(rad)*m, z = pz + cos(rad)*m, rad = yaw + 180 + aci
        float aci = Mth.wrapDegrees((float) (Math.toDegrees(Math.atan2(-dx, dz)) - (p.getYRot() + 180.0)));
        float pitch = 0.9f + r.nextFloat() * 0.2f;
        Net.ses(p, ModRegistry.KIRK_TIK.get(), aci, (float) m, 0.7f, pitch);
    }

    /** Bakılmadan yakına gelen kırkayak: fısıltı, hafif korku artışı, sessizce kaybolur. */
    private static void kaybol(ServerPlayer p, PlayerState st, Kirkayak k) {
        Net.ses(p, ModRegistry.FISILTI.get(), 0.0f, 2.0f, 1.0f, 0.6f);
        st.korku = Math.min(100f, st.korku + 8f);
        kaldir(k, st);
    }

    private static void kaldir(Kirkayak k, PlayerState st) {
        k.discard();
        st.kirkId = null;
    }
}
