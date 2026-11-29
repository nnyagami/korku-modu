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
 * ilerlemesi kendi kalıcı verisinde tutulur (bit maskesi).
 */
final class Notlar {

    static final int TOPLAM = 6;
    static final int HEPSI = (1 << TOPLAM) - 1;

    private static final String ETIKET = "korkumodu_kayitlar";
    private static final String ANAHTAR_NOT = "not";

    private static final String[][] METIN = {
        {
            "— Kayıt 1 —",
            "Kapının önünde yine ayak sesleri vardı. Dışarı baktım, kimse yoktu.",
            "Ama çimler ezilmişti. Sanki biri tam penceremin altında durmuş, beklemişti."
        },
        {
            "— Kayıt 2 —",
            "Karşı evdeki ışıklar gece on ikiden sonra yanmaya başladı.",
            "Komşu üç gündür ortada yok. Evin içinden fısıltıya benzer bir ses geliyor."
        },
        {
            "— Kayıt 3 —",
            "Gölgelerin yönü değişiyor. Bunu dün fark ettim.",
            "Bugün hiçbirine bakmamaya karar verdim. Yine de sayıyorum: bir, iki, üç..."
        },
        {
            "— Kayıt 4 —",
            "Ona bakmamam gerektiğini biliyorum. Ama bakmadığımda yaklaşıyor.",
            "Baktığımda donuyor. Sanki bunu öğrendi ve artık sabırlı."
        },
        {
            "— Kayıt 5 —",
            "Bu gece meşaleler kendiliğinden söndü. Karanlıkta bir şey fısıldıyordu.",
            "Benim adımı değil. Senin adını söylüyordu."
        },
        {
            "— Kayıt 6 —",
            "Bunu okuyorsan fark edilmişsin demektir. Sakin ol.",
            "Gece bitmek üzere... Ya da değil. Kapıyı kapatma. Arkana bakma."
        }
    };

    private Notlar() {}

    static int bulunan(ServerPlayer p) {
        return p.getPersistentData().getInt(ETIKET);
    }

    static boolean hepsiBulundu(ServerPlayer p) {
        return (bulunan(p) & HEPSI) == HEPSI;
    }

    /** Oyuncunun henüz bulmadığı bir notu, önünde ~10-14 blok uzakta yere düşürür. */
    static void spawn(ServerPlayer p, ServerLevel level, RandomSource r) {
        int mask = bulunan(p);
        List<Integer> bos = new ArrayList<>();
        for (int i = 0; i < TOPLAM; i++) {
            if ((mask & (1 << i)) == 0) bos.add(i);
        }
        if (bos.isEmpty()) return;

        int idx = bos.get(r.nextInt(bos.size()));
        double yaw = Math.toRadians(p.getYRot() + (r.nextInt(121) - 60));
        double mesafe = 10 + r.nextInt(5);
        double x = p.getX() - Math.sin(yaw) * mesafe;
        double z = p.getZ() + Math.cos(yaw) * mesafe;
        BlockPos bp = BlockPos.containing(x, p.getY(), z);
        if (!level.hasChunkAt(bp)) return;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bp.getX(), bp.getZ());

        ItemStack s = new ItemStack(ModRegistry.NOT.get());
        s.getOrCreateTag().putInt(ANAHTAR_NOT, idx);
        level.addFreshEntity(new ItemEntity(level, x, y + 0.5, z, s));
    }

    /** Bir not toplandığında: ilerlemeyi kaydet, zil sesi ve bilgi mesajı. */
    static void topla(ServerPlayer p, ItemStack s) {
        if (!s.hasTag() || !s.getTag().contains(ANAHTAR_NOT)) return;
        int idx = s.getTag().getInt(ANAHTAR_NOT);
        if (idx < 0 || idx >= TOPLAM) return;

        int onceki = bulunan(p);
        if ((onceki & (1 << idx)) != 0) return; // zaten bulunmuş

        int mask = onceki | (1 << idx);
        p.getPersistentData().putInt(ETIKET, mask);

        Net.ses(p, ModRegistry.ZIL.get(), 0f, 1.5f, 1.0f, 1.0f);
        p.sendSystemMessage(Component.literal("Kayıt bulundu (" + Integer.bitCount(mask) + "/" + TOPLAM + ")")
                .withStyle(ChatFormatting.GRAY));
        if (mask == HEPSI) {
            p.sendSystemMessage(Component.literal("Tüm kayıtlar bulundu. Bir şey artık seni fark etti.")
                    .withStyle(ChatFormatting.DARK_RED));
        }
    }

    /** Sağ tıklayınca notun metnini sohbette gösterir. */
    static void oku(ServerPlayer p, ItemStack s) {
        if (!s.hasTag() || !s.getTag().contains(ANAHTAR_NOT)) {
            p.sendSystemMessage(Component.literal("Okunacak bir şey yok.").withStyle(ChatFormatting.GRAY));
            return;
        }
        int idx = s.getTag().getInt(ANAHTAR_NOT);
        if (idx < 0 || idx >= TOPLAM) return;
        for (String satir : METIN[idx]) {
            p.sendSystemMessage(Component.literal(satir).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }
}
