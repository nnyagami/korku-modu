package com.korkumodu;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Fısıldayan davranışı: karanlıkta oyuncuya yürür, aydınlıkta (meşale, fener) geri çekilir.
 * Yürürken ayak sesi çıkarır. Oyuncudan 10 bloktan uzaktayken 3 saniyede bir mp3 çağrısı yapar.
 * 2 bloktan yakına gelirse saldırır (haç varsa püskürtülür). 2 dakika sonra kaybolur.
 */
final class FisildayanYonetici {

    /** Fısıldayan'ın en uzun ömrü (tick): 2 dakika. */
    static final long OMUR_TICK = 120L * 20L;
    /** Saldırıdan sonra yeni bir Fısıldayan için bekleme (tick): 5 dakika. */
    static final long BEKLEME_TICK = 5L * 60L * 20L;
    /** Bu mesafeden uzaktayken mp3 çağrısı yapılır (blok). */
    static final double CAGRI_MESAFE = 10.0;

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

    /** Her 5 tickte bir çağrılır: Fısıldayan'ı yürütür, seslerini çalar veya kaldırır. */
    static void yonet(ServerPlayer p, ServerLevel level, boolean gece, PlayerState st) {
        Entity e = level.getEntity(st.fisId);
        if (!(e instanceof Fisildayan f) || !f.isAlive()) {
            st.fisId = null;
            return;
        }

        long zaman = level.getGameTime();
        if (!gece || zaman - st.fisSure > OMUR_TICK) {
            f.discard();
            st.fisId = null;
            return;
        }

        Vec3 fark = p.position().subtract(f.position());
        double mesafe = fark.length();
        if (mesafe > 45) {
            f.discard();
            st.fisId = null;
            return;
        }
        if (mesafe < 2.2) {
            saldiri(p, level, st, f);
            return;
        }

        // Karanlıkta oyuncuya yürür, aydınlıkta (meşale, fener) geri çekilir
        int isik = level.getMaxLocalRawBrightness(f.blockPosition());
        if (isik >= 8) {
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

    private static void saldiri(ServerPlayer p, ServerLevel level, PlayerState st, Entity f) {
        RandomSource r = p.getRandom();
        ItemStack hac = HacItem.bul(p);
        if (hac != null) {
            HacItem.kullan(p, hac);
            p.sendSystemMessage(Component.literal("Haç onu geri püskürttü.").withStyle(ChatFormatting.GOLD));
        } else {
            p.hurt(level.damageSources().mobAttack((LivingEntity) f), 2.0f);
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, false, false));
            p.sendSystemMessage(Component.literal("...seni duydum.").withStyle(ChatFormatting.DARK_RED));
            st.korku = Math.min(100f, st.korku + 15f);
            Net.ses(p, ModRegistry.FISILTI.get(), r.nextInt(41) - 20, 2, 1.8f, 0.5f);
        }
        f.discard();
        st.fisId = null;
        st.fisBekleme = level.getGameTime() + BEKLEME_TICK;
    }
}
