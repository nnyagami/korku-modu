package com.korkumodu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Sadece istemci: HUD. Kenar nabzı ve kararma, yüzdeli korku barı (renk gerilime göre değişir),
 * kayıt ilerleme noktaları ve elde (veya yan elde) haç varsa eşya ikonu ile dayanıklılığı.
 */
@Mod.EventBusSubscriber(modid = "korkumodu", value = Dist.CLIENT)
public final class ClientHud {

    private static volatile float hedef = 0f;   // sunucudan gelen korku
    private static float gorunen = 0f;          // ekranda yumuşatılmış değer
    private static final int KENAR = 30;

    private static final int BAR_W = 100;
    private static final int NOKTA_W = 12;
    private static final int NOKTA_ARA = 3;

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
        gorunen += (hedef - gorunen) * 0.08f;
        float k = Math.max(0f, Math.min(100f, gorunen));

        GuiGraphics g = e.getGuiGraphics();
        int w = e.getWindow().getGuiScaledWidth();
        int h = e.getWindow().getGuiScaledHeight();

        if (Config.KORKU_HUD.get()) {
            korkuGostergesi(g, h, k);
        }
        if (Config.KAYIT_NOTLARI.get()) {
            kayitNoktalari(g, Minecraft.getInstance());
        }
        hacGostergesi(g, Minecraft.getInstance(), w, h);
    }

    /** Korku göstergeleri: kalp atışı kenarı ve sol altta korku barı. */
    private static void korkuGostergesi(GuiGraphics g, int h, float k) {
        int w = Minecraft.getInstance().getWindow().getGuiScaledWidth();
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

        korkuBari(g, Minecraft.getInstance(), h, k);
    }

    /** Sol altta yüzdeli korku barı. Renk: sakin mavi-gri, sonra turuncu, en son kırmızı. */
    private static void korkuBari(GuiGraphics g, Minecraft mc, int h, float k) {
        int x = 10;
        int y = h - 14;
        int dolu = (int) (BAR_W * k / 100f);

        g.fill(x - 1, y - 1, x + BAR_W + 1, y + 5, 0xAA000000);
        g.fill(x, y, x + dolu, y + 4, gerilimRengi(k));
        // 25, 50, 75 işaretleri
        for (int t = 25; t <= 75; t += 25) {
            int tx = x + BAR_W * t / 100;
            g.fill(tx, y, tx + 1, y + 4, 0xAA000000);
        }
    }

    private static int gerilimRengi(float k) {
        if (k < 40f) return 0xFF5B7A99;
        if (k < 70f) return 0xFFC77A1A;
        return 0xFFD02020;
    }

    /** Sol üstte kayıt ilerlemesi: bulunan her not için dolu bir nokta. */
    private static void kayitNoktalari(GuiGraphics g, Minecraft mc) {
        int mask = ClientNotlar.getMask();
        int x = 10;
        int y = 10;
        for (int i = 0; i < Notlar.TOPLAM; i++) {
            int nx = x + i * (NOKTA_W + NOKTA_ARA);
            boolean bulundu = (mask & (1 << i)) != 0;
            g.fill(nx, y, nx + NOKTA_W, y + 6, bulundu ? 0xFFB8903A : 0x66000000);
        }
    }

    /** Elde haç varsa sağ altta ikonu (dayanıklılık çubuğu dahil) gösterir. */
    private static void hacGostergesi(GuiGraphics g, Minecraft mc, int w, int h) {
        LocalPlayer p = mc.player;
        if (p == null) return;

        ItemStack hac = null;
        ItemStack yan = p.getOffhandItem();
        if (yan.getItem() instanceof HacItem) {
            hac = yan;
        } else {
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (s.getItem() instanceof HacItem) {
                    hac = s;
                    break;
                }
            }
        }
        if (hac == null) return;

        int x = w - 34;
        int y = h - 46;
        g.fill(x - 4, y - 4, x + 20, y + 20, 0x88000000);
        g.renderItem(hac, x, y);
    }
}
