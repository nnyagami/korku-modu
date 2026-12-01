package com.korkumodu;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/** Toplanabilir kayıt notu. Sağ tıklayınca kağıt ekranında okunur. */
public class NotItem extends Item {

    public NotItem() {
        super(new Item.Properties().stacksTo(16));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        int idx = Notlar.indeks(s);
        if (level.isClientSide && idx >= 0) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientNotEkrani.ac(idx));
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }
}
