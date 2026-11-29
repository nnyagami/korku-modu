package com.korkumodu;

import net.minecraftforge.common.ForgeConfigSpec;

/** Mod ayarları: config/korkumodu-common.toml dosyasında düzenlenir. */
public final class Config {

    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.ConfigValue<String> HEDEF_ISIM;
    public static final ForgeConfigSpec.DoubleValue YOGUNLUK;
    public static final ForgeConfigSpec.BooleanValue KISISEL_SAKALAR;

    public static final ForgeConfigSpec.DoubleValue JUMPSCARE_SANS;
    public static final ForgeConfigSpec.IntValue JUMPSCARE_BEKLEME_DK;
    public static final ForgeConfigSpec.IntValue JUMPSCARE_MIN_KORKU;

    public static final ForgeConfigSpec.BooleanValue GOZETLEYICI;
    public static final ForgeConfigSpec.BooleanValue ISIK_SONDURME;
    public static final ForgeConfigSpec.BooleanValue KORKU_HUD;
    public static final ForgeConfigSpec.BooleanValue SIS;
    public static final ForgeConfigSpec.BooleanValue KAYIT_NOTLARI;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("genel");
        HEDEF_ISIM = b.comment("Hedef oyuncunun adı (kişisel şakalarda kullanılır).")
                .define("hedefIsim", "Doğukan");
        YOGUNLUK = b.comment("Genel olay yoğunluğu (0.25 - 3.0). Yüksek = daha sık olay.")
                .defineInRange("yogunluk", 1.0, 0.25, 3.0);
        KISISEL_SAKALAR = b.comment("İsme özel mesajlar, sahte Herobrine ve sahte 'ayrıldı' mesajı.")
                .define("kisiselSakalar", true);
        b.pop();

        b.push("jumpscare");
        JUMPSCARE_SANS = b.comment("Geceleri her kontrolde (5 saniyede bir) jumpscare ihtimali.")
                .defineInRange("sans", 0.003, 0.0, 0.05);
        JUMPSCARE_BEKLEME_DK = b.comment("İki jumpscare arasındaki minimum bekleme (dakika).")
                .defineInRange("beklemeDakika", 10, 1, 120);
        JUMPSCARE_MIN_KORKU = b.comment("Jumpscare için gereken minimum korku seviyesi (0-100).")
                .defineInRange("minKorku", 50, 0, 100);
        b.pop();

        b.push("ozellikler");
        GOZETLEYICI = b.comment("Gözetleyici (Weeping Angel benzeri zombi) açık mı?")
                .define("gozetleyici", true);
        ISIK_SONDURME = b.comment("Yakındaki meşaleler rastgele düşsün mü?")
                .define("isikSondurme", true);
        KORKU_HUD = b.comment("Korku barı ve kenar kararması gösterilsin mi? (sadece istemci)")
                .define("korkuHud", true);
        SIS = b.comment("Korku yükseldikçe sis (görüş mesafesi kısalması)? (sadece istemci)")
                .define("sis", true);
        KAYIT_NOTLARI = b.comment("Gece yere düşen toplanabilir kayıt notları (6 parça hikâye).")
                .define("kayitNotlari", true);
        b.pop();

        SPEC = b.build();
    }

    private Config() {}
}
