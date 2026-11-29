package com.korkumodu;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.ForgeRegistries;

public final class Net {

    private static final String VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("korkumodu", "main"),
            () -> VERSION,
            VERSION::equals,
            VERSION::equals);

    private Net() {}

    public static void register() {
        CHANNEL.registerMessage(0, JumpscarePacket.class,
                JumpscarePacket::encode, JumpscarePacket::new, JumpscarePacket::handle);
        CHANNEL.registerMessage(1, KorkuPacket.class,
                KorkuPacket::encode, KorkuPacket::new, KorkuPacket::handle);
        CHANNEL.registerMessage(2, SesPacket.class,
                SesPacket::encode, SesPacket::new, SesPacket::handle);
    }

    /** Sadece bu oyuncunun istemcisinde 1 saniyelik jumpscare. */
    public static void jumpscare(ServerPlayer p) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new JumpscarePacket());
    }

    /** Korku seviyesini oyuncunun HUD'ına gönder. */
    public static void korku(ServerPlayer p, float deger) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new KorkuPacket(deger));
    }

    /**
     * Sadece bu oyuncunun duyacağı bir ses.
     * aci: arkadan sapma (derece, 0 = tam arkada), mesafe: blok cinsinden.
     */
    public static void ses(ServerPlayer p, SoundEvent s, float aci, float mesafe, float vol, float pitch) {
        ResourceLocation id = ForgeRegistries.SOUND_EVENTS.getKey(s);
        if (id == null) return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new SesPacket(id, aci, mesafe, vol, pitch));
    }
}
