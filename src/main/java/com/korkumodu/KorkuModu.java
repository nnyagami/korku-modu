package com.korkumodu;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod("korkumodu")
public class KorkuModu {

    private static final String[] MESAJLAR = {
        "Arkanda biri var...",
        "Seni izliyorum.",
        "Yalnız değilsin.",
        "Kaçamazsın.",
        "Işıkları söndürme..."
    };

    public KorkuModu() {
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (!(e.player instanceof ServerPlayer p)) return;
        if (p.tickCount % 100 != 0) return; // her 5 saniyede bir

        ServerLevel level = p.serverLevel();
        RandomSource r = p.getRandom();
        long t = level.getDayTime() % 24000L;
        boolean gece = t >= 13000L && t <= 23000L;

        // Rastgele korkutucu ses
        if (r.nextFloat() < (gece ? 0.25f : 0.05f)) {
            SoundEvent[] sesler = {
                SoundEvents.ENDERMAN_STARE, SoundEvents.GHAST_AMBIENT,
                SoundEvents.WITHER_AMBIENT, SoundEvents.ZOMBIE_AMBIENT
            };
            p.playNotifySound(sesler[r.nextInt(sesler.length)], SoundSource.AMBIENT,
                    1.0f, 0.6f + r.nextFloat() * 0.4f);
        }

        if (!gece) return;

        // Ürpertici mesaj
        if (r.nextFloat() < 0.05f) {
            p.sendSystemMessage(Component.literal(MESAJLAR[r.nextInt(MESAJLAR.length)])
                    .withStyle(ChatFormatting.DARK_RED));
        }

        // Ani karanlık
        if (r.nextFloat() < 0.08f) {
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, false));
        }

        // Jumpscare: arkanda "Gölge" zombisi belirir
        if (r.nextFloat() < 0.04f) {
            Zombie golge = EntityType.ZOMBIE.create(level);
            if (golge != null) {
                Vec3 bakis = p.getLookAngle();
                Vec3 konum = p.position().subtract(bakis.x * 4, 0, bakis.z * 4);
                golge.moveTo(konum.x, konum.y, konum.z, p.getYRot(), 0);
                golge.setCustomName(Component.literal("Gölge").withStyle(ChatFormatting.DARK_RED));
                level.addFreshEntity(golge);
                p.playNotifySound(SoundEvents.ENDERMAN_SCREAM, SoundSource.HOSTILE, 1.0f, 0.7f);
            }
        }
    }
}
