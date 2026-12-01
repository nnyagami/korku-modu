package com.korkumodu;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/** Sunucudan istemciye kayıt ilerlemesini (bulunan notların bit maskesi) gönderir. */
public class NotDurumuPacket {

    private final int mask;

    public NotDurumuPacket(int mask) {
        this.mask = mask;
    }

    public NotDurumuPacket(FriendlyByteBuf buf) {
        this.mask = buf.readInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(mask);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> ClientNotlar.setMask(mask));
        c.setPacketHandled(true);
    }
}
