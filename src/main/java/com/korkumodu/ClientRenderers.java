package com.korkumodu;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Sadece istemci: yaratıkların görünümlerini ve modellerini kaydeder. */
@Mod.EventBusSubscriber(modid = "korkumodu", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientRenderers {

    private ClientRenderers() {}

    @SubscribeEvent
    public static void kaydet(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModRegistry.FISILDAYAN.get(), FisildayanRenderer::new);
        e.registerEntityRenderer(ModRegistry.KIRKAYAK.get(), KirkayakRenderer::new);
        e.registerEntityRenderer(ModRegistry.BAKAN.get(), BakanRenderer::new);
    }

    @SubscribeEvent
    public static void katmanlar(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(KirkayakModel.LAYER, KirkayakModel::katmanTanimi);
    }
}
