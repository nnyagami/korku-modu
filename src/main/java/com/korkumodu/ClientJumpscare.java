package com.korkumodu;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Sadece istemci: 1 saniyelik jumpscare. Akış: kırmızı flaş + görsel anında gelir,
 * son 250 ms'de solar. Ses oyuncunun arkasından çalar.
 */
@Mod.EventBusSubscriber(modid = "korkumodu", value = Dist.CLIENT)
public final class ClientJumpscare {

    private static final ResourceLocation TEX =
            new ResourceLocation("korkumodu", "textures/gui/jumpscare.png");
    // jumpscare.png boyutları (1008x1046)
    private static final int IMG_W = 1008;
    private static final int IMG_H = 1046;
    private static final long SURE_MS = 1000L;
    private static final long SOLMA_MS = 250L;
    private static final long FLAS_MS = 90L;

    private static volatile long baslangic = -1000000L;

    private ClientJumpscare() {}

    public static void trigger() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) return;

        baslangic = System.currentTimeMillis();

        // Oyuncunun baktığı yönün tersinde, ~3 blok uzakta, hafif rastgele açıda
        double aci = Math.toRadians(p.getYRot() + 180.0 + (Math.random() - 0.5) * 60.0);
        double mesafe = 3.0;
        double x = p.getX() - Math.sin(aci) * mesafe;
        double z = p.getZ() + Math.cos(aci) * mesafe;
        double y = p.getY() + 1.0;

        mc.level.playLocalSound(x, y, z, SoundEvents.ENDERMAN_SCREAM,
                SoundSource.HOSTILE, 4.0f, 0.5f, false);
        mc.level.playLocalSound(x, y, z, SoundEvents.GHAST_SCREAM,
                SoundSource.HOSTILE, 3.0f, 0.6f, false);
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Post e) {
        if (e.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) return;

        long gecen = System.currentTimeMillis() - baslangic;
        if (gecen < 0 || gecen > SURE_MS) return;

        float alpha = 1f;
        if (gecen > SURE_MS - SOLMA_MS) {
            alpha = (SURE_MS - gecen) / (float) SOLMA_MS;
        }

        GuiGraphics g = e.getGuiGraphics();
        int w = e.getWindow().getGuiScaledWidth();
        int h = e.getWindow().getGuiScaledHeight();

        if (gecen < FLAS_MS) {
            g.fill(0, 0, w, h, 0xCC990000);
        }

        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, alpha);
        g.blit(TEX, 0, 0, w, h, 0.0f, 0.0f, IMG_W, IMG_H, IMG_W, IMG_H);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }
}
