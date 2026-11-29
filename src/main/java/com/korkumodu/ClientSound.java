package com.korkumodu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.registries.ForgeRegistries;

/** Sadece istemcide: oyuncunun arkasında (veya yanında) yerel ses çalar. */
public final class ClientSound {

    private ClientSound() {}

    public static void cal(ResourceLocation id, float aci, float mesafe, float vol, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) return;

        SoundEvent s = ForgeRegistries.SOUND_EVENTS.getValue(id);
        if (s == null) return;

        double rad = Math.toRadians(p.getYRot() + 180.0 + aci);
        double x = p.getX() - Math.sin(rad) * mesafe;
        double z = p.getZ() + Math.cos(rad) * mesafe;
        mc.level.playLocalSound(x, p.getY() + 1.0, z, s, SoundSource.AMBIENT, vol, pitch, false);
    }
}
