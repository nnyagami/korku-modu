package com.korkumodu;

import java.util.function.Supplier;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public class SesPacket {

    private final ResourceLocation id;
    private final float aci;
    private final float mesafe;
    private final float vol;
    private final float pitch;

    public SesPacket(ResourceLocation id, float aci, float mesafe, float vol, float pitch) {
        this.id = id;
        this.aci = aci;
        this.mesafe = mesafe;
        this.vol = vol;
        this.pitch = pitch;
    }

    public SesPacket(FriendlyByteBuf buf) {
        this.id = buf.readResourceLocation();
        this.aci = buf.readFloat();
        this.mesafe = buf.readFloat();
        this.vol = buf.readFloat();
        this.pitch = buf.readFloat();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeResourceLocation(id);
        buf.writeFloat(aci);
        buf.writeFloat(mesafe);
        buf.writeFloat(vol);
        buf.writeFloat(pitch);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> ClientSound.cal(id, aci, mesafe, vol, pitch));
        c.setPacketHandled(true);
    }
}
