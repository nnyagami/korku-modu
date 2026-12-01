package com.korkumodu;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Kırkayak: karanlık mağaralarda, oyuncunun arkasından sessizce yaklaşan dev bir böcek.
 * Zarar vermez. Ona bakıldığında donar, bakılmadığında yaklaşır ve çok yakına gelirse
 * fısıltıyla kaybolur. Hareketi {@link KirkayakYonetici} yönetir; yapay zekası yoktur.
 */
public class Kirkayak extends Monster {

    public Kirkayak(EntityType<? extends Monster> tip, Level level) {
        super(tip, level);
    }

    public static AttributeSupplier.Builder ozellikler() {
        return Monster.createMonsterAttributes();
    }

    @Override
    protected void registerGoals() {
        // Yapay zekası yok: hareketi KirkayakYonetici yönetir. Saldırmaz.
    }

    @Override
    public boolean removeWhenFarAway(double mesafe) {
        return false;
    }
}
