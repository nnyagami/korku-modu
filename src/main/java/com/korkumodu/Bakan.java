package com.korkumodu;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Bakan: bembeyaz, sabit duran bir varlık. Hiç hareket etmez, saldırmaz ve zarar almaz.
 * Yalnızca yakınındaki oyuncuyu yüzüyle takip eder (her tick bakış yönü güncellenir).
 * Mekanların içinde doğar; dış dünyada doğal olarak çıkmaz (MobCategory.MISC).
 */
public class Bakan extends Zombie {

    public Bakan(EntityType<? extends Zombie> tip, Level level) {
        super(tip, level);
    }

    public static AttributeSupplier.Builder ozellikler() {
        return Zombie.createAttributes();
    }

    @Override
    protected void registerGoals() {
        // Hiç yapay zekası yok: yerinde durur.
    }

    @Override
    public boolean removeWhenFarAway(double mesafe) {
        return false;
    }

    /** Zarar yok: hiçbir hasar etkilemez. */
    @Override
    public boolean isInvulnerableTo(DamageSource kaynak) {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        Level dunya = this.getCommandSenderWorld();
        if (!dunya.isClientSide) {
            Player p = dunya.getNearestPlayer(this, 24.0);
            if (p != null) {
                this.lookAt(EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
            }
        }
    }
}
