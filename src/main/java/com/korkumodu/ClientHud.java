package com.korkumodu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Sadece istemci: korku barı ve korku arttıkça kenarların kararması. */
@Mod.EventBusSubscriber(modid = "korkumodu", value = Dist.CLIENT)
public final class ClientHud {

    private static volatile float korku = 0f;
    private static final int KENAR = 28;

    private ClientHud() {}

    public static void setKorku(float deger) {
        korku = deger;
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Post e) {
        if (e.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) return;
        if (!Config.KORKU_HUD.get()) return;

        float k = korku;
        GuiGraphics g = e.getGuiGraphics();
        int w = e.getWindow().getGuiScaledWidth();
        int h = e.getWindow().getGuiScaledHeight();

        // Korku 25'i geçince kenarlar kararır (en fazla ~150/255 alfa)
        if (k > 25f) {
            int alpha = (int) (Math.min(1f, (k - 25f) / 75f) * 150f);
            int renk = alpha << 24;
            g.fill(0, 0, w, KENAR, renk);
            g.fill(0, h - KENAR, w, h, renk);
            g.fill(0, 0, KENAR, h, renk);
            g.fill(w - KENAR, 0, w, h, renk);
        }

        // Korku barı (sol alt)
        int bw = 80;
        int dolu = (int) (bw * Math.min(100f, k) / 100f);
        g.fill(10, h - 14, 10 + bw, h - 10, 0x88000000);
        g.fill(10, h - 14, 10 + dolu, h - 10, 0xFFAA1010);
    }
}
