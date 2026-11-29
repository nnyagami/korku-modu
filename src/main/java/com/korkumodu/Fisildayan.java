package com.korkumodu;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;

/**
 * Fısıldayan: karanlıkta sana doğru süzülür, ışıkta geri çekilir. Kendi yapay zekası yoktur;
 * hareketi {@link FisildayanYonetici} yönetir. Görünüm olarak zombi modelini kullanır.
 */
public class Fisildayan extends Zombie {

    public Fisildayan(EntityType<? extends Zombie> tip, Level level) {
        super(tip, level);
    }

    public static AttributeSupplier.Builder ozellikler() {
        return Zombie.createAttributes();
    }

    @Override
    protected void registerGoals() {
        // Yapay zekası yok: hareketi FisildayanYonetici yönetir.
    }

    @Override
    public boolean removeWhenFarAway(double mesafe) {
        return false;
    }
}
