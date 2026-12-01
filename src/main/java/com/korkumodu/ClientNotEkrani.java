package com.korkumodu;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Sadece istemci: kayıt notunu eski bir kağıt gibi gösterir. İlerleme noktaları
 * (6 parça) altta görünür. Kapatmak için "Kapat", ESC veya envanter tuşu.
 */
public class ClientNotEkrani extends Screen {

    private static final int PANEL_W = 300;
    private static final int PANEL_H = 200;
    private static final int DUS = 0x88000000;
    private static final int KAGIT = 0xFFD9C29A;
    private static final int CERCEVE = 0xFF2B1A0E;
    private static final int YAZI = 0xFF2A1A0C;
    private static final int BASLIK = 0xFF5A1010;

    private final int idx;

    private ClientNotEkrani(int idx) {
        super(Component.literal("Kayıt"));
        this.idx = idx;
    }

    /** Sağ tıklanan notun ekranını açar. */
    public static void ac(int idx) {
        if (idx < 0 || idx >= Notlar.TOPLAM) return;
        Minecraft.getInstance().setScreen(new ClientNotEkrani(idx));
    }

    private int panelX() {
        return width / 2 - PANEL_W / 2;
    }

    private int panelY() {
        return height / 2 - PANEL_H / 2;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        super.render(g, mx, my, partialTick);
        g.fill(0, 0, width, height, DUS);

        int px = panelX();
        int py = panelY();
        g.fill(px - 3, py - 3, px + PANEL_W + 3, py + PANEL_H + 3, CERCEVE);
        g.fill(px, py, px + PANEL_W, py + PANEL_H, KAGIT);

        String[] satirlar = Notlar.METIN[idx];
        g.drawCenteredString(font, Component.literal(satirlar[0]), width / 2, py + 14, BASLIK);

        int y = py + 36;
        for (int i = 1; i < satirlar.length; i++) {
            List<FormattedCharSequence> parcalar = font.split(Component.literal(satirlar[i]), PANEL_W - 44);
            for (FormattedCharSequence parca : parcalar) {
                g.drawString(font, parca, px + 22, y, YAZI, false);
                y += 11;
            }
            y += 6;
        }

        // İlerleme: bulunan notlar dolu, bulunmayanlar boş
        int mask = ClientNotlar.getMask();
        int baslangicX = width / 2 - (Notlar.TOPLAM * 13 - 3) / 2;
        // Kapat düğmesiyle çakışmasın diye ilerleme alanı yukarıda tutulur
        int noktaY = py + PANEL_H - 62;
        for (int i = 0; i < Notlar.TOPLAM; i++) {
            int nx = baslangicX + i * 13;
            boolean bulundu = (mask & (1 << i)) != 0;
            g.fill(nx, noktaY, nx + 10, noktaY + 8, bulundu ? 0xFF8A5A1A : 0x44000000);
        }
        g.drawCenteredString(font, Component.literal(Integer.bitCount(mask) + "/" + Notlar.TOPLAM),
                width / 2, noktaY + 11, YAZI);

        int[] kb = kapatKutusu();
        boolean ustunde = mx >= kb[0] && mx <= kb[0] + kb[2] && my >= kb[1] && my <= kb[1] + kb[3];
        g.fill(kb[0], kb[1], kb[0] + kb[2], kb[1] + kb[3], ustunde ? 0xFF7A2020 : BASLIK);
        g.drawCenteredString(font, Component.literal("Kapat"), kb[0] + kb[2] / 2, kb[1] + 5, 0xFFF0E6D2);
    }

    /** Kapat düğmesinin dikdörtgeni: {x, y, genişlik, yükseklik}. */
    private int[] kapatKutusu() {
        return new int[] {width / 2 - 40, panelY() + PANEL_H - 26, 80, 18};
    }

    @Override
    public boolean mouseClicked(double mx, double my, int tus) {
        int[] kb = kapatKutusu();
        if (mx >= kb[0] && mx <= kb[0] + kb[2] && my >= kb[1] && my <= kb[1] + kb[3]) {
            onClose();
            return true;
        }
        return super.mouseClicked(mx, my, tus);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
