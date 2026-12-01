package com.korkumodu;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;

/** Sadece istemci: Bakan'ı bembeyaz dokuyla çizer. */
public class BakanRenderer extends ZombieRenderer {

    private static final ResourceLocation DOKU =
            new ResourceLocation("korkumodu", "textures/entity/bakan.png");

    public BakanRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(Zombie z) {
        return DOKU;
    }
}
