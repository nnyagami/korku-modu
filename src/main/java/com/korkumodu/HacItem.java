package com.korkumodu;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Koruyucu haç: envanterde (ana el veya yan el) taşınırken korku birikimini yavaşlatır,
 * bir jumpscare veya Fısıldayan saldırısını engeller. Her engelleme dayanıklılıktan düşer.
 */
public class HacItem extends Item {

    public HacItem() {
        super(new Item.Properties().stacksTo(1).durability(50));
    }

    /** Oyuncunun envanterindeki (yan el dahil) ilk haçı döndürür; yoksa null. */
    public static ItemStack bul(ServerPlayer p) {
        ItemStack yan = p.getOffhandItem();
        if (yan.getItem() instanceof HacItem) return yan;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.getItem() instanceof HacItem) return s;
        }
        return null;
    }

    /** Bir engelleme için haçın dayanıklılığını 1 düşürür; kırılırsa yok olur. */
    public static void kullan(ServerPlayer p, ItemStack s) {
        if (s.hurt(1, p.getRandom(), p)) {
            s.shrink(1);
        }
    }
}
