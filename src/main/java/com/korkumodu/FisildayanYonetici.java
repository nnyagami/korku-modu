package com.korkumodu;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Fısıldayan davranışı: karanlıkta oyuncuya yürür, aydınlıkta (meşale, fener) geri çekilir.
 * Yürürken ayak sesi çıkarır. Oyuncudan 10 bloktan uzaktayken 3 saniyede bir mp3 çağrısı yapar.
 * 2 bloktan yakına gelirse saldırır (haç varsa püskürtülür). 2 dakika sonra kaybolur.
 *
 * Final flawer: yalnızca son mekanda (tüm kayıtlar bulununca) doğar. Yenilebilir, kaybolmaz,
 * ışıktan çekilmez; doğduktan sonra {@link Mekan#DURMA_TICK} kadar kıpırdamadan bakar.
 * Yenince hikâye biter ({@link Flawer#yendi}).
 */
final class FisildayanYonetici {

    /** Normal Fısıldayan'ın en uzun ömrü (tick): 2 dakika. */
    static final long OMUR_TICK = 120L * 20L;
    /** Saldırıdan sonra yeni bir Fısıldayan için bekleme (tick): 5 dakika. */
    static final long BEKLEME_TICK = 5L * 60L * 20L;
    /** Bu mesafeden uzaktayken mp3 çağrısı yapılır (blok). */
    static final double CAGRI_MESAFE = 10.0;

    /** Final flawer'ı işaretleyen varlık etiketi (kalıcı veri). */
    static final String FINAL_ETIKET = "korkumodu_final";
    /** Final flawer'ın canı. */
    static final double FINAL_CAN = 60.0;
    /** Final'in iki saldırısı arasındaki süre (tick): 1.5 saniye. */
    static final long FINAL_SALDIRI_ARALIK = 30L;
    /** Final'in tek vuruş hasarı (kalp cinsinden 1.5 kalp). */
    static final float FINAL_HASAR = 3.0f;

    private FisildayanYonetici() {}

    /** Oyuncunun arkasında (18-22 blok uzakta) yeni bir Fısıldayan doğurur. */
    static void dogur(ServerPlayer p, ServerLevel level, RandomSource r, PlayerState st) {
        double aci = Math.toRadians(p.getYRot() + 180.0 + (r.nextInt(81) - 40));
        double mesafe = 18 + r.nextInt(5);
        double x = p.getX() - Math.sin(aci) * mesafe;
        double z = p.getZ() + Math.cos(aci) * mesafe;
        BlockPos bp = BlockPos.containing(x, p.getY(), z);
        if (!level.hasChunkAt(bp)) return;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bp.getX(), bp.getZ());

        Fisildayan f = ModRegistry.FISILDAYAN.get().create(level);
        if (f == null) return;
        f.moveTo(x, y, z, p.getYRot(), 0.0f);
        f.setPersistenceRequired();
        level.addFreshEntity(f);

        st.fisId = f.getUUID();
        st.fisSure = level.getGameTime();
        st.fisSes = 0;
    }

    /**
     * Son mekanda final flawer'ı doğurur. Doğduğunda kıpırdamadan oyuncuya bakar (yüzleşme),
     * sonra yürümeye ve vurmaya başlar.
     */
    static void dogurFinalAt(ServerPlayer p, ServerLevel level, double x, double y, double z, PlayerState st) {
        Fisildayan f = ModRegistry.FISILDAYAN.get().create(level);
        if (f == null) return;
        f.getPersistentData().putBoolean(FINAL_ETIKET, true);
        f.getAttribute(Attributes.MAX_HEALTH).setBaseValue(FINAL_CAN);
        f.setHealth((float) FINAL_CAN);
        f.setCustomName(Component.literal(Flawer.AD));
        f.setCustomNameVisible(false);
        f.moveTo(x, y, z, Mekan.yon(x, z, p.getX(), p.getZ()), 0.0f);
        f.setPersistenceRequired();
        level.addFreshEntity(f);

        long zaman = level.getGameTime();
        st.fisId = f.getUUID();
        st.fisSure = zaman;
        st.fisSes = 0;
        st.fisDurmaBitis = zaman + Mekan.DURMA_TICK;
        st.korku = Math.min(100f, st.korku + 20f);

        RandomSource r = p.getRandom();
        Net.ses(p, ModRegistry.STATIK_RADYO.get(), r.nextInt(41) - 20, 4, 1.2f, 0.8f);
        Flawer.tepki(p, r, Flawer.FINAL);
    }

    /** Her 5 tickte bir çağrılır: Fısıldayan'ı yürütür, seslerini çalar veya kaldırır. */
    static void yonet(ServerPlayer p, ServerLevel level, boolean gece, PlayerState st) {
        Entity e = level.getEntity(st.fisId);
        if (!(e instanceof Fisildayan f) || !f.isAlive()) {
            st.fisId = null;
            return;
        }

        boolean finalMi = f.getPersistentData().getBoolean(FINAL_ETIKET);
        long zaman = level.getGameTime();

        // Final yüzleşme: kıpırdamadan bakar
        if (finalMi && zaman < st.fisDurmaBitis) {
            f.getNavigation().stop();
            f.lookAt(EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
            return;
        }

        if (!finalMi && (!gece || zaman - st.fisSure > OMUR_TICK)) {
            kaldir(f, st);
            return;
        }

        Vec3 fark = p.position().subtract(f.position());
        double mesafe = fark.length();
        if (!finalMi && mesafe > 45) {
            kaldir(f, st);
            return;
        }
        if (mesafe < 2.2) {
            if (finalMi) {
                finalSaldiri(p, level, st, f);
            } else {
                saldiri(p, level, st, f);
            }
            return;
        }

        if (finalMi) {
            // Final: ışıktan çekilmez, durmadan yaklaşır
            f.getNavigation().moveTo(p.getX(), p.getY(), p.getZ(), 1.3);
        } else if (level.getMaxLocalRawBrightness(f.blockPosition()) >= 8) {
            // Aydınlıkta geri çekilir
            Vec3 geri = f.position().subtract(fark.normalize().scale(6.0));
            f.getNavigation().moveTo(geri.x, geri.y, geri.z, 1.1);
        } else {
            f.getNavigation().moveTo(p.getX(), p.getY(), p.getZ(), 1.2);
        }
        f.getLookControl().setLookAt(p, 30.0f, 30.0f);

        // Ses: yürürken her saniye ayak sesi, oyuncudan uzaktayken 3 saniyede bir mp3 çağrısı
        st.fisSes += 5;
        if (st.fisSes % 20 == 0) {
            Net.sesKonum(p, ModRegistry.FIS_ADIM.get(), f.getX(), f.getZ(), 2.0f,
                    0.8f + p.getRandom().nextFloat() * 0.1f);
        }
        if (st.fisSes >= 60) {
            st.fisSes = 0;
            if (mesafe > CAGRI_MESAFE) {
                Net.sesKonum(p, ModRegistry.FISILDAYAN_CAGRI.get(), f.getX(), f.getZ(), 4.0f, 1.0f);
            }
        }
    }

    /** Normal Fısıldayan: vurur ya da haçla püskürtülür, sonra kaybolur ve bekleme başlar. */
    private static void saldiri(ServerPlayer p, ServerLevel level, PlayerState st, Entity f) {
        RandomSource r = p.getRandom();
        ItemStack hac = HacItem.bul(p);
        if (hac != null) {
            HacItem.kullan(p, hac);
            Flawer.tepki(p, r, Flawer.PUSKUR);
        } else {
            p.hurt(level.damageSources().mobAttack((LivingEntity) f), 2.0f);
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, false, false));
            Flawer.tepki(p, r, Flawer.SALDIRI);
            st.korku = Math.min(100f, st.korku + 15f);
            Net.ses(p, ModRegistry.FISILTI.get(), r.nextInt(41) - 20, 2, 1.8f, 0.5f);
            Net.ses(p, ModRegistry.NEFES_YAKIN.get(), r.nextInt(41) - 20, 1, 1.4f, 0.9f);
        }
        f.discard();
        st.fisId = null;
        st.fisBekleme = level.getGameTime() + BEKLEME_TICK;
    }

    /** Final flawer: kaybolmaz; saldırısı süreli, haç da onu püskürtür. */
    private static void finalSaldiri(ServerPlayer p, ServerLevel level, PlayerState st, Entity f) {
        long zaman = level.getGameTime();
        if (zaman < st.fisSaldiri) return;
        st.fisSaldiri = zaman + FINAL_SALDIRI_ARALIK;

        RandomSource r = p.getRandom();
        ItemStack hac = HacItem.bul(p);
        if (hac != null) {
            HacItem.kullan(p, hac);
            Flawer.tepki(p, r, Flawer.PUSKUR);
            return;
        }
        p.hurt(level.damageSources().mobAttack((LivingEntity) f), FINAL_HASAR);
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false));
        st.korku = Math.min(100f, st.korku + 8f);
        Flawer.tepki(p, r, Flawer.SALDIRI);
    }

    private static void kaldir(Entity f, PlayerState st) {
        f.discard();
        st.fisId = null;
    }
}
