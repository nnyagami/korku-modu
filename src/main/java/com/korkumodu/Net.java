package com.korkumodu;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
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
        CHANNEL.registerMessage(3, NotDurumuPacket.class,
                NotDurumuPacket::encode, NotDurumuPacket::new, NotDurumuPacket::handle);
    }

    /** Sadece bu oyuncunun istemcisinde jumpscare. tur: 0, 1 veya 2 (her biri %33). */
    public static void jumpscare(ServerPlayer p, int tur) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new JumpscarePacket(tur));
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

    /** Kayıt ilerlemesini oyuncunun istemcisine gönder (bulunan notların bit maskesi). */
    public static void notDurumu(ServerPlayer p, int mask) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new NotDurumuPacket(mask));
    }

    /** Sesi dünyadaki (x, z) konumundan çalar: istemcide aynı yere yerleştirilir. */
    public static void sesKonum(ServerPlayer p, SoundEvent s, double x, double z, float vol, float pitch) {
        double dx = x - p.getX();
        double dz = z - p.getZ();
        double m = Math.sqrt(dx * dx + dz * dz);
        // ClientSound: x = px - sin(rad)*m, z = pz + cos(rad)*m, rad = yaw + 180 + aci
        float aci = Mth.wrapDegrees((float) (Math.toDegrees(Math.atan2(-dx, dz)) - (p.getYRot() + 180.0)));
        ses(p, s, aci, (float) Math.max(0.5, m), vol, pitch);
    }
}
