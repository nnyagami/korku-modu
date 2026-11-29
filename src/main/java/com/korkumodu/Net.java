package com.korkumodu;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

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
    }

    /** Sadece bu oyuncunun istemcisinde jumpscare'i tetikler. */
    public static void jumpscare(ServerPlayer p) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new JumpscarePacket());
    }
}
