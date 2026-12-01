package com.korkumodu;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;

/** Sadece istemci: Fısıldayan'ı kendi skin'iyle (fotoğraf gövde, cartoon yüz) çizer. */
public class FisildayanRenderer extends ZombieRenderer {

    private static final ResourceLocation DOKU =
            new ResourceLocation("korkumodu", "textures/entity/fisildayan.png");

    public FisildayanRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(Zombie z) {
        return DOKU;
    }
}
