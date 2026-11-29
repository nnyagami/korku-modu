package com.korkumodu;

import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod("korkumodu")
public class KorkuModu {

    // Kurbanın adı: mesajlarda bu isim kullanılır. İstediğin gibi değiştir.
    private static final String HEDEF = "Doğukan";

    // Nadir jumpscare: iki jumpscare arası en az 10 dakika (12000 tick)
    private static final long JUMPSCARE_BEKLEME = 12000L;
    // Her kontrolde (5 saniyede bir, geceleri) ihtimal: ~%0.3 -> ortalama yarım saate yakın
    private static final float JUMPSCARE_IHTIMAL = 0.003f;

    private static final String[] MESAJLAR = {
        "%s... seni görüyorum.",
        "%s, arkana bakma.",
        "Neden hâlâ buradasın, %s?",
        "%s, yalnız değilsin.",
        "Işıkları söndürme, %s..."
    };

    private UUID golgeId = null;
    private int bakmaSayaci = 0;
    private long sonJumpscare = -1000000L; // oyun zamanı (tick)

    public KorkuModu() {
        Net.register();
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (!(e.player instanceof ServerPlayer p)) return;
        if (p.tickCount % 5 != 0) return;

        ServerLevel level = p.serverLevel();
        RandomSource r = p.getRandom();
        long t = level.getDayTime() % 24000L;
        boolean gece = t >= 13000L && t <= 23000L;

        golgeyiYonet(p, level, gece);

        if (p.tickCount % 100 != 0) return; // her 5 saniyede bir

        // Rastgele korkutucu ses (gündüz de nadiren)
        if (r.nextFloat() < (gece ? 0.25f : 0.05f)) {
            SoundEvent[] sesler = {
                SoundEvents.ENDERMAN_STARE, SoundEvents.GHAST_AMBIENT,
                SoundEvents.WITHER_AMBIENT, SoundEvents.ZOMBIE_AMBIENT
            };
            p.playNotifySound(sesler[r.nextInt(sesler.length)], SoundSource.AMBIENT,
                    1.0f, 0.6f + r.nextFloat() * 0.4f);
        }

        if (!gece) return;

        long zaman = level.getGameTime();

        // Nadir jumpscare: bekleme süresi dolduysa küçük bir ihtimalle
        if (zaman - sonJumpscare > JUMPSCARE_BEKLEME && r.nextFloat() < JUMPSCARE_IHTIMAL) {
            jumpscare(p, zaman);
        }

        // Sahte sesler: arkandan adım, kapı, sandık
        if (r.nextFloat() < 0.12f) {
            SoundEvent[] sahte = {
                SoundEvents.ZOMBIE_STEP, SoundEvents.GRAVEL_STEP,
                SoundEvents.WOODEN_DOOR_OPEN, SoundEvents.WOODEN_DOOR_CLOSE,
                SoundEvents.CHEST_OPEN
            };
            double aci = Math.toRadians(p.getYRot() + 180.0 + (r.nextInt(81) - 40));
            double mesafe = 4 + r.nextInt(6);
            level.playSound(null, p.getX() - Math.sin(aci) * mesafe, p.getY(),
                    p.getZ() + Math.cos(aci) * mesafe,
                    sahte[r.nextInt(sahte.length)], SoundSource.AMBIENT, 1.0f, 0.9f);
        }

        // İsmine özel mesaj (ekranın altında ve sohbette)
        if (r.nextFloat() < 0.06f) {
            String m = String.format(MESAJLAR[r.nextInt(MESAJLAR.length)], HEDEF);
            if (r.nextBoolean()) {
                p.displayClientMessage(Component.literal(m).withStyle(ChatFormatting.DARK_RED), true);
            } else {
                p.sendSystemMessage(Component.literal(m).withStyle(ChatFormatting.DARK_RED));
            }
        }

        // Sahte Herobrine sohbeti
        if (r.nextFloat() < 0.03f) {
            p.sendSystemMessage(Component.literal("<Herobrine> " + HEDEF + ", arkana bak."));
        }

        // Sahte "oyundan ayrıldı" mesajı + kendi adıyla yazılmış sahte mesaj
        if (r.nextFloat() < 0.015f) {
            p.sendSystemMessage(Component.translatable("multiplayer.player.left", p.getDisplayName())
                    .withStyle(ChatFormatting.YELLOW));
            p.sendSystemMessage(Component.literal("<" + p.getName().getString() + "> neden arkamdasın"));
        }

        // Ani karanlık
        if (r.nextFloat() < 0.06f) {
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, false));
        }

        // Gözetleyiciyi doğur (açık havada, arkandan 28 blok uzakta)
        if (golgeId == null && r.nextFloat() < 0.12f && level.canSeeSky(p.blockPosition())) {
            golgeDogur(p, level, r);
        }
    }

    private void jumpscare(ServerPlayer p, long zaman) {
        sonJumpscare = zaman;
        Net.jumpscare(p);
    }

    private void golgeDogur(ServerPlayer p, ServerLevel level, RandomSource r) {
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
        golgeId = golge.getUUID();
        bakmaSayaci = 0;
    }

    // Weeping Angel mantığı: bakmadığında yaklaşır, bakınca donar
    private void golgeyiYonet(ServerPlayer p, ServerLevel level, boolean gece) {
        if (golgeId == null) return;
        Entity golge = level.getEntity(golgeId);
        if (golge == null || !golge.isAlive()) {
            golgeId = null;
            return;
        }
        if (!gece) { // sabah olunca kaybolur
            golge.discard();
            golgeId = null;
            return;
        }

        Vec3 fark = golge.position().subtract(p.position());
        double mesafe = fark.length();
        Vec3 yon = fark.normalize();
        boolean bakiyor = p.getLookAngle().normalize().dot(yon) > 0.85 && p.hasLineOfSight(golge);

        if (bakiyor) {
            bakmaSayaci += 5;
            // Uzun süre gözünü ayırmazsan sessizce kaybolur
            if (bakmaSayaci > 120 && mesafe > 6) {
                p.playNotifySound(SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0f, 0.5f);
                golge.discard();
                golgeId = null;
            }
            return;
        }
        bakmaSayaci = 0;

        if (mesafe < 3.5) { // yakalandın: jumpscare + kısa körlük
            jumpscare(p, p.serverLevel().getGameTime());
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false));
            p.displayClientMessage(Component.literal(HEDEF + "...").withStyle(ChatFormatting.DARK_RED), true);
            golge.discard();
            golgeId = null;
            return;
        }

        double nx = golge.getX() - yon.x * 0.9;
        double nz = golge.getZ() - yon.z * 0.9;
        int ny = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(nx), (int) Math.floor(nz));
        golge.teleportTo(nx, ny, nz);
        golge.lookAt(EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
    }
}
