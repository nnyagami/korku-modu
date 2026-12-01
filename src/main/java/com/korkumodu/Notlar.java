package com.korkumodu;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Kayıt notları: 6 parçalık bir hikâye. Oyuncu notları gece bulur, her oyuncunun
 * ilerlemesi kendi kalıcı verisinde tutulur (bit maskesi). Metinler istemcideki
 * kağıt ekranında okunur ({@link ClientNotEkrani}).
 */
final class Notlar {

    static final int TOPLAM = 6;
    static final int HEPSI = (1 << TOPLAM) - 1;

    private static final String ETIKET = "korkumodu_kayitlar";
    private static final String ANAHTAR_NOT = "not";

    /** Her notun ilk satırı başlık, kalanı gövde metnidir. */
    static final String[][] METIN = {
        {
            "— Kayıt 1 —",
            "Kapının önünde yine ayak sesleri vardı. Dışarı baktım, kimse yoktu.",
            "Ama çimler ezilmişti. Sanki biri tam penceremin altında durup beklemişti."
        },
        {
            "— Kayıt 2 —",
            "Karşı evdeki ışıklar gece on ikiden sonra yanmaya başladı.",
            "Komşum üç gündür ortada yok. Evin içinden bir fısıltı geliyor."
        },
        {
            "— Kayıt 3 —",
            "Gölgelerin yönü değişiyor. Bunu dün fark ettim.",
            "Bugün hiçbirine bakmamaya karar verdim. Yine de sayıyorum: bir, iki, üç..."
        },
        {
            "— Kayıt 4 —",
            "Ona bakmamam gerektiğini biliyorum. Ama bakmadığımda yaklaşıyor.",
            "Baktığımda donuyor. Bunu öğrendi ve artık sabırlı."
        },
        {
            "— Kayıt 5 —",
            "Bu gece meşaleler kendiliğinden söndü. Karanlıkta bir şey fısıldıyordu.",
            "Benim adımı değil. Bir başkasının adını söylüyordu: flawer."
        },
        {
            "— Kayıt 6 —",
            "Bunu okuyorsan fark edilmişsin demektir. Adı flawer. Yenilebilir mi, bilmiyorum.",
            "Tüm kayıtları bulduğunda gelecek. Kapıyı kapatma. Arkana bakma."
        }
    };

    private Notlar() {}

    static int bulunan(ServerPlayer p) {
        return p.getPersistentData().getInt(ETIKET);
    }

    static boolean hepsiBulundu(ServerPlayer p) {
        return (bulunan(p) & HEPSI) == HEPSI;
    }

    /** Notun sıra numarası (0-5). Not değilse -1. Hem sunucuda hem istemcide çalışır. */
    static int indeks(ItemStack s) {
        if (!s.hasTag() || !s.getTag().contains(ANAHTAR_NOT)) return -1;
        int idx = s.getTag().getInt(ANAHTAR_NOT);
        return (idx >= 0 && idx < TOPLAM) ? idx : -1;
    }

    /** Notu verilen konuma (mekan odasının içine) yerleştirir. */
    static void yerlestir(ServerLevel level, double x, double y, double z, int idx) {
        ItemStack s = new ItemStack(ModRegistry.NOT.get());
        s.getOrCreateTag().putInt(ANAHTAR_NOT, idx);
        ItemEntity it = new ItemEntity(level, x, y, z, s);
        it.setUnlimitedLifetime(); // not yere düşüp kaybolmasın: oyuncu odada uzun kalabilir
        level.addFreshEntity(it);
    }

    /** Bir not toplandığında: ilerlemeyi kaydet, istemciye bildir, zil sesi ve bilgi mesajı. */
    static void topla(ServerPlayer p, ItemStack s) {
        int idx = indeks(s);
        if (idx < 0) return;

        int onceki = bulunan(p);
        if ((onceki & (1 << idx)) != 0) return; // zaten bulunmuş

        int mask = onceki | (1 << idx);
        p.getPersistentData().putInt(ETIKET, mask);
        Net.notDurumu(p, mask);

        Net.ses(p, ModRegistry.ZIL.get(), 0f, 1.5f, 1.0f, 1.0f);
        p.sendSystemMessage(Component.literal("Kayıt bulundu (" + Integer.bitCount(mask) + "/" + TOPLAM + ")")
                .withStyle(ChatFormatting.GRAY));
        Flawer.kayitBulundu(p, mask);
        Mekan.cikisIste(p); // not alınınca oyuncu uyanır ve eve döner
    }
}
