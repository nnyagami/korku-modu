package com.korkumodu;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/** Jumpscare isteği. tur: hangi jumpscare (0, 1 veya 2). */
public class JumpscarePacket {

    private final int tur;

    public JumpscarePacket(int tur) {
        this.tur = tur;
    }

    public JumpscarePacket(FriendlyByteBuf buf) {
        this.tur = buf.readByte();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeByte(tur);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> ClientJumpscare.trigger(tur));
        c.setPacketHandled(true);
    }
}
