package com.korkumodu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Sadece istemci: korku barı (yumuşak geçişli) ve korku arttıkça kenarların
 * kalp atışı gibi nabız atması.
 */
@Mod.EventBusSubscriber(modid = "korkumodu", value = Dist.CLIENT)
public final class ClientHud {

    private static volatile float hedef = 0f;   // sunucudan gelen korku
    private static float gorunen = 0f;          // ekranda yumuşatılmış değer
    private static final int KENAR = 30;

    private ClientHud() {}

    public static void setKorku(float deger) {
        hedef = deger;
    }

    /** Ekranda yumuşatılmış korku değeri (sis gibi diğer istemci efektleri için). */
    public static float getGorunen() {
        return gorunen;
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Post e) {
        if (e.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) return;
        if (!Config.KORKU_HUD.get()) return;

        gorunen += (hedef - gorunen) * 0.08f;
        float k = Math.max(0f, Math.min(100f, gorunen));

        GuiGraphics g = e.getGuiGraphics();
        int w = e.getWindow().getGuiScaledWidth();
        int h = e.getWindow().getGuiScaledHeight();
        long now = System.currentTimeMillis();

        // Kalp atışı: korku arttıkça hızlanır (1000 ms -> 300 ms)
        double periyot = Math.max(300.0, 1000.0 - k * 7.0);
        double nabiz = 0.5 + 0.5 * Math.sin(2.0 * Math.PI * now / periyot);

        // Kenar kararması: 25'ten sonra başlar, nabızla birlikte atar
        if (k > 25f) {
            double yogunluk = Math.min(1.0, (k - 25.0) / 75.0);
            int alpha = (int) (yogunluk * 160.0 * (0.55 + 0.45 * nabiz));
            int renk = alpha << 24;
            g.fill(0, 0, w, KENAR, renk);
            g.fill(0, h - KENAR, w, h, renk);
            g.fill(0, 0, KENAR, h, renk);
            g.fill(w - KENAR, 0, w, h, renk);
        }

        // Korku barı (sol alt)
        int bw = 80;
        int dolu = (int) (bw * k / 100f);
        int dolguRenk = k > 70f ? 0xFFFF2020 : 0xFFAA1010;
        g.fill(10, h - 14, 10 + bw, h - 10, 0x88000000);
        g.fill(10, h - 14, 10 + dolu, h - 10, dolguRenk);

        Minecraft mc = Minecraft.getInstance();
        g.drawString(mc.font, "KORKU", 10, h - 24, 0xAAAAAA, true);
    }
}
