package com.korkumodu;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Sadece istemci: kırkayağı dev boyutta çizer (model 2 kat büyütülür). */
public class KirkayakRenderer extends MobRenderer<Kirkayak, KirkayakModel> {

    private static final ResourceLocation DOKU =
            new ResourceLocation("korkumodu", "textures/entity/kirkayak.png");

    public KirkayakRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new KirkayakModel(ctx.bakeLayer(KirkayakModel.LAYER)), 0.8f);
    }

    @Override
    public ResourceLocation getTextureLocation(Kirkayak k) {
        return DOKU;
    }

    @Override
    protected void scale(Kirkayak k, PoseStack ps, float kismiTick) {
        ps.scale(3.2f, 3.2f, 3.2f);
    }
}
