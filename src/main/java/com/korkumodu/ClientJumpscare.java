package com.korkumodu;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Sadece istemci: 1 saniyelik jumpscare. Üç görsel ve her biri kendi sesiyle (%33 eşit şans).
 * Görsel yüksekliğe sığdırılır, kenarlar siyah. Akış: kırmızı flaş + görsel anında gelir,
 * son 250 ms'de solar. Ses oyuncunun arkasından çalar.
 */
@Mod.EventBusSubscriber(modid = "korkumodu", value = Dist.CLIENT)
public final class ClientJumpscare {

    /** Jumpscare sayısı. Her biri eşit olasılıkla seçilir. */
    public static final int TUR_SAYISI = 3;

    private static final ResourceLocation[] TEX = {
            new ResourceLocation("korkumodu", "textures/gui/jumpscare.png"),
            new ResourceLocation("korkumodu", "textures/gui/jumpscare_2.png"),
            new ResourceLocation("korkumodu", "textures/gui/jumpscare_3.png"),
    };
    // Görsel boyutları (piksel): 0 = IMG_4556 (1008x1046), 1-2 = fotoğraflar (415x739)
    private static final int[] IMG_W = {1008, 415, 415};
    private static final int[] IMG_H = {1046, 739, 739};

    private static final long SURE_MS = 1000L;
    private static final long SOLMA_MS = 250L;
    private static final long FLAS_MS = 90L;

    private static volatile long baslangic = -1000000L;
    private static volatile int tur = 0;

    private ClientJumpscare() {}

    public static void trigger(int secilen) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) return;

        tur = Math.max(0, Math.min(TUR_SAYISI - 1, secilen));
        baslangic = System.currentTimeMillis();

        // Oyuncunun baktığı yönün tersinde, ~3 blok uzakta, hafif rastgele açıda
        double aci = Math.toRadians(p.getYRot() + 180.0 + (Math.random() - 0.5) * 60.0);
        double mesafe = 3.0;
        double x = p.getX() - Math.sin(aci) * mesafe;
        double z = p.getZ() + Math.cos(aci) * mesafe;
        double y = p.getY() + 1.0;

        SoundEvent s = tur == 0 ? ModRegistry.JUMP_ULU.get()
                : tur == 1 ? ModRegistry.JUMP_BAS_TIZ.get()
                : ModRegistry.FISILDAYAN_CAGRI.get();
        mc.level.playLocalSound(x, y, z, s, SoundSource.HOSTILE, 4.0f, 1.0f, false);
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
        } else {
            int siyah = ((int) (alpha * 255f) & 0xFF) << 24;
            g.fill(0, 0, w, h, siyah);
        }

        // Görseli yüksekliğe sığdır, yatayda ortala (oran korunur)
        int t = tur;
        float olcek = h / (float) IMG_H[t];
        int cizW = Math.round(IMG_W[t] * olcek);
        int x0 = (w - cizW) / 2;

        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, alpha);
        g.blit(TEX[t], x0, 0, cizW, h, 0.0f, 0.0f, IMG_W[t], IMG_H[t], IMG_W[t], IMG_H[t]);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }
}
