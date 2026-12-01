package com.korkumodu;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;

/**
 * Fısıldayan: karanlıkta sana doğru yürür, ışıkta geri çekilir. Ölümsüzdür: hiçbir hasar
 * ona zarar vermez. Yapay zekası yoktur; hareketi {@link FisildayanYonetici} yönetir.
 * Görünüm olarak zombi modelini ve özel skin'ini kullanır.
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

    /** Ölümsüz: yanma, düşme, oyuncu saldırısı, her şey etkisiz. */
    @Override
    public boolean isInvulnerableTo(DamageSource kaynak) {
        return true;
    }
}
