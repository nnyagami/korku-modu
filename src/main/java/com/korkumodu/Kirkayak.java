package com.korkumodu;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Kırkayak: karanlık mağaralarda oyuncuya sessizce yaklaşan dev bir böcek. Canı 40 (eski 20).
 * Bakılmadığında yaklaşır, bakılınca donar, yakınına gelince oyuncuya saldırır.
 * Hareketi {@link KirkayakYonetici} yönetir; yapay zekası yoktur.
 */
public class Kirkayak extends Monster {

    /** Kırkayağın canı (2 kat: 40). */
    public static final double CAN = 40.0;

    public Kirkayak(EntityType<? extends Monster> tip, Level level) {
        super(tip, level);
    }

    public static AttributeSupplier.Builder ozellikler() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, CAN);
    }

    @Override
    protected void registerGoals() {
        // Yapay zekası yok: hareketi KirkayakYonetici yönetir.
    }

    @Override
    public boolean removeWhenFarAway(double mesafe) {
        return false;
    }
}
