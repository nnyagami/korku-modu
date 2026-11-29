package com.korkumodu;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Sadece istemci: korku yükseldikçe görüş mesafesi kısalır (sis). */
@Mod.EventBusSubscriber(modid = "korkumodu", value = Dist.CLIENT)
public final class ClientFog {

    private static final float EN_KISA_GORUS = 35f;

    private ClientFog() {}

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog e) {
        if (!Config.SIS.get()) return;

        float k = ClientHud.getGorunen();
        if (k < 40f) return;

        float t = Math.min(0.9f, (k - 40f) / 50f);
        float uzak = e.getFarPlaneDistance();
        e.setFarPlaneDistance(uzak + (EN_KISA_GORUS - uzak) * t);
    }
}
