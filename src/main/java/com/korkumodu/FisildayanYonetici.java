package com.korkumodu;

import net.minecraft.ChatFormatting;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Fısıldayan davranışı: karanlıkta (ışık < 8) yaklaşır, aydınlıkta geri çekilir.
 * 2 bloktan yakına gelirse saldırır (haç varsa püskürtülür). 2 dakika sonra kaybolur.
 */
final class FisildayanYonetici {

    /** Fısıldayan'ın en uzun ömrü (tick): 2 dakika. */
    static final long OMUR_TICK = 120L * 20L;
    /** Saldırıdan sonra yeni bir Fısıldayan için bekleme (tick): 5 dakika. */
    static final long BEKLEME_TICK = 5L * 60L * 20L;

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
        f.setNoAi(true);
        f.setPersistenceRequired();
        level.addFreshEntity(f);

        st.fisId = f.getUUID();
        st.fisSure = level.getGameTime();
    }

    /** Her 5 tickte bir çağrılır: Fısıldayan'ı hareket ettirir veya kaldırır. */
    static void yonet(ServerPlayer p, ServerLevel level, boolean gece, PlayerState st) {
        Entity f = level.getEntity(st.fisId);
        if (f == null || !f.isAlive()) {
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

        // Karanlıkta yaklaş, aydınlıkta (meşale, fener) geri çekil
        Vec3 yon = fark.normalize();
        int isik = level.getMaxLocalRawBrightness(f.blockPosition());
        double adim = isik >= 8 ? -0.25 : 0.45;
        double nx = f.getX() + yon.x * adim;
        double nz = f.getZ() + yon.z * adim;
        int ny = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (int) Math.floor(nx), (int) Math.floor(nz));
        f.teleportTo(nx, ny, nz);
        f.lookAt(EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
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
