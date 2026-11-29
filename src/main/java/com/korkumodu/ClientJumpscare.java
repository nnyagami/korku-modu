package com.korkumodu;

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
 * Sadece istemcide çalışır: 1 saniyeliğine tam ekran görsel + arkadan aşırı yüksek ses.
 */
@Mod.EventBusSubscriber(modid = "korkumodu", value = Dist.CLIENT)
public final class ClientJumpscare {

    private static final ResourceLocation TEX =
            new ResourceLocation("korkumodu", "textures/gui/jumpscare.png");
    // jumpscare.png boyutları (1008x1046)
    private static final int IMG_W = 1008;
    private static final int IMG_H = 1046;
    private static final long SURE_MS = 1000L;

    private static volatile long bitis = 0L;

    private ClientJumpscare() {}

    public static void trigger() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) return;

        bitis = System.currentTimeMillis() + SURE_MS;

        // Oyuncunun baktığı yönün tam tersinde, ~3 blok uzakta, hafif rastgele açıda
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
        if (System.currentTimeMillis() > bitis) return;

        GuiGraphics g = e.getGuiGraphics();
        int w = e.getWindow().getGuiScaledWidth();
        int h = e.getWindow().getGuiScaledHeight();
        g.blit(TEX, 0, 0, w, h, 0.0f, 0.0f, IMG_W, IMG_H, IMG_W, IMG_H);
    }
}
