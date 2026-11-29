package com.korkumodu;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public class KorkuPacket {

    private final float deger;

    public KorkuPacket(float deger) {
        this.deger = deger;
    }

    public KorkuPacket(FriendlyByteBuf buf) {
        this.deger = buf.readFloat();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeFloat(deger);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> ClientHud.setKorku(deger));
        c.setPacketHandled(true);
    }
}
