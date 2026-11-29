package com.korkumodu;

import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Sadece istemci: Fısıldayan'ın görünümünü kaydeder (zombi modeli). */
@Mod.EventBusSubscriber(modid = "korkumodu", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientRenderers {

    private ClientRenderers() {}

    @SubscribeEvent
    public static void kaydet(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModRegistry.FISILDAYAN.get(), ZombieRenderer::new);
    }
}
