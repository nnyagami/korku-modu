package com.korkumodu;

import net.minecraftforge.common.ForgeConfigSpec;

/** Mod ayarları: config/korkumodu-common.toml dosyasında düzenlenir. */
public final class Config {

    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.ConfigValue<String> HEDEF_ISIM;
    public static final ForgeConfigSpec.IntValue ZORLUK;
    public static final ForgeConfigSpec.DoubleValue YOGUNLUK;
    public static final ForgeConfigSpec.BooleanValue KISISEL_SAKALAR;

    public static final ForgeConfigSpec.DoubleValue JUMPSCARE_SANS;
    public static final ForgeConfigSpec.IntValue JUMPSCARE_BEKLEME_DK;
    public static final ForgeConfigSpec.IntValue JUMPSCARE_MIN_KORKU;

    public static final ForgeConfigSpec.BooleanValue GOZETLEYICI;
    public static final ForgeConfigSpec.BooleanValue FISILDAYAN;
    public static final ForgeConfigSpec.BooleanValue ISIK_SONDURME;
    public static final ForgeConfigSpec.BooleanValue KAYIT_NOTLARI;
    public static final ForgeConfigSpec.BooleanValue KORKU_HUD;
    public static final ForgeConfigSpec.BooleanValue SIS;
    public static final ForgeConfigSpec.BooleanValue KIRKAYAK;
    public static final ForgeConfigSpec.BooleanValue MEKANLAR;
    public static final ForgeConfigSpec.DoubleValue KIRKAYAK_HASAR;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("genel");
        HEDEF_ISIM = b.comment("Hedef oyuncunun adı (kişisel şakalarda kullanılır).")
                .define("hedefIsim", "Doğukan");
        ZORLUK = b.comment("Zorluk: 1 = kolay (olaylar %40 daha seyrek), 2 = orta, 3 = zor (%50 daha sık).")
                .defineInRange("zorluk", 2, 1, 3);
        YOGUNLUK = b.comment("Genel olay yoğunluğu çarpanı (0.25 - 3.0). Zorlukla birlikte çalışır.")
                .defineInRange("yogunluk", 1.0, 0.25, 3.0);
        KISISEL_SAKALAR = b.comment("Kişisel sohbet: hedefin adıyla yazan flawer, sahte 'ayrıldı' mesajı ve isim şakaları.")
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
        GOZETLEYICI = b.comment("Gözetleyici (bakınca donan, bakmayınca yaklaşan) açık mı?")
                .define("gozetleyici", true);
        FISILDAYAN = b.comment("Fısıldayan (karanlıkta kovalar, ışıkta geri çekilir) açık mı?")
                .define("fisildayan", true);
        ISIK_SONDURME = b.comment("Yakındaki meşaleler rastgele düşsün mü?")
                .define("isikSondurme", true);
        KAYIT_NOTLARI = b.comment("Kayıt notları (6 parça hikâye): her biri kapalı bir mekanda saklı.")
                .define("kayitNotlari", true);
        KORKU_HUD = b.comment("Korku barı ve kenar nabzı gösterilsin mi? (sadece istemci)")
                .define("korkuHud", true);
        SIS = b.comment("Korku yükseldikçe sis (görüş mesafesi kısalması)? (sadece istemci)")
                .define("sis", true);
        KIRKAYAK = b.comment("Gizli kırkayak (karanlık mağaralarda sessizce yaklaşır ve saldırır) açık mı?")
                .define("kirkayak", true);
        MEKANLAR = b.comment("Oyuncu rastgele anlarda kapalı mekanlara (6 kayıt odası + son oda) ışınlansın mı?")
                .define("mekanlar", true);
        KIRKAYAK_HASAR = b.comment("Kırkayağın oyuncuya tek vuruşta verdiği hasar (4 = 2 kalp). Haç varsa engellenir.")
                .defineInRange("kirkayakHasar", 4.0, 0.0, 20.0);
        b.pop();

        SPEC = b.build();
    }

    private Config() {}
}
