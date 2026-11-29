package com.korkumodu;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Weeping Angel benzeri gözetleyici: bakmadığında yaklaşır, baktığında donar.
 * Her oyuncunun kendi gözetleyicisi vardır.
 */
final class Gozetleyici {

    private Gozetleyici() {}

    static void dogur(ServerPlayer p, ServerLevel level, RandomSource r, PlayerState st) {
        double aci = Math.toRadians(p.getYRot() + 180.0 + (r.nextInt(121) - 60));
        double x = p.getX() - Math.sin(aci) * 28;
        double z = p.getZ() + Math.cos(aci) * 28;
        BlockPos bp = BlockPos.containing(x, p.getY(), z);
        if (!level.hasChunkAt(bp)) return;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bp.getX(), bp.getZ());

        Zombie golge = EntityType.ZOMBIE.create(level);
        if (golge == null) return;
        golge.moveTo(x, y, z, 0.0f, 0.0f);
        golge.setNoAi(true);
        golge.setSilent(true);
        golge.setInvulnerable(true);
        golge.setPersistenceRequired();
        golge.lookAt(EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
        level.addFreshEntity(golge);
        st.golgeId = golge.getUUID();
        st.bakmaSayaci = 0;
    }

    static void yonet(ServerPlayer p, ServerLevel level, boolean gece, PlayerState st) {
        Entity golge = level.getEntity(st.golgeId);
        if (golge == null || !golge.isAlive()) {
            st.golgeId = null;
            return;
        }
        if (!gece) { // sabah olunca kaybolur
            golge.discard();
            st.golgeId = null;
            return;
        }

        Vec3 fark = golge.position().subtract(p.position());
        double mesafe = fark.length();
        Vec3 yon = fark.normalize();
        boolean bakiyor = p.getLookAngle().normalize().dot(yon) > 0.85 && p.hasLineOfSight(golge);

        if (bakiyor) {
            st.bakmaSayaci += 5;
            // Uzun süre gözünü ayırmazsan sessizce kaybolur
            if (st.bakmaSayaci > 120 && mesafe > 6) {
                p.playNotifySound(SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0f, 0.5f);
                golge.discard();
                st.golgeId = null;
            }
            return;
        }
        st.bakmaSayaci = 0;

        if (mesafe < 3.5) { // yakalandın: jumpscare + kısa körlük + isim
            Olaylar.jumpscare(p, st, level.getGameTime());
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false));
            p.displayClientMessage(Component.literal(Config.HEDEF_ISIM.get() + "...")
                    .withStyle(ChatFormatting.DARK_RED), true);
            golge.discard();
            st.golgeId = null;
            return;
        }

        // Korku arttıkça gözetleyici biraz daha hızlı yaklaşır
        double adim = 0.9 * (1.0 + st.korku / 200.0);
        double nx = golge.getX() - yon.x * adim;
        double nz = golge.getZ() - yon.z * adim;
        int ny = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(nx), (int) Math.floor(nz));
        golge.teleportTo(nx, ny, nz);
        golge.lookAt(EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
    }
}
