package com.korkumodu;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraftforge.common.util.FakePlayerFactory;

/**
 * flawer: hikâyenin asıl karakteri. Bütün konuşmaları sunucu sohbetinden, gerçek bir oyuncu
 * yazmış gibi gelir ("&lt;flawer&gt; ..."). Oyuncunun Tab listesinde de "flawer" adıyla görünür.
 * Tüm kayıtlar bulunduğunda gelir; yenilirse hikâye biter.
 */
final class Flawer {

    static final String AD = "flawer";
    static final UUID ID = UUID.nameUUIDFromBytes("korkumodu:flawer".getBytes(StandardCharsets.UTF_8));

    /** Oyuncunun kalıcı verisinde: flawer yenildi mi? */
    static final String YENILDI_ETIKET = "korkumodu_flawer_yenildi";

    // Havuz numaraları (HAVUZ dizisinin indeksleri)
    static final int GENEL = 0;
    static final int ISIMLI = 1;
    static final int HIKAYE = 2;
    static final int FINAL = 3;
    static final int HAC = 4;
    static final int PUSKUR = 5;
    static final int SALDIRI = 6;
    static final int KAYIT = 7;
    static final int FINAL_GIRIS = 8;
    static final int FINAL_OLUM = 9;
    static final int RAGE = 10;
    static final int PRE_JUMP = 11;
    static final int CEVAP = 12;

    /** Jumpscare'den birkaç saniye önce yazılan satır. */
    static final String PRE_JUMP_METIN = "ARKANDAYIM ARKDANDAYIM ARKANDAYIM";

    /** Oyuncu sohbet ettiğinde (bir süre sonra) verilen cevap. */
    private static final String[] CEVAP_METIN = {
        "banamı diyorsun?"
    };

    /** Ragebait satırları: isim içermez, kişisel mod kapalıyken de çalar. */
    private static final String[] RAGE_METIN = {
        "ağlaa",
        "sonn",
        "ahahaha",
        "korkakk",
        "ne ayağın titriyo",
        "bak bak bak",
        "tık tık tık",
        "eyvah eyvah",
        "uyuyamıcaksın",
        "e bi dur len",
        "bi bak arkana",
        "gidemezsin",
        "ağlamak yok",
        "kardeşim sakin ol",
        "yaa çok korkak",
        "ahh ne güzel kaçıyosun",
        "bu oyunda çıkış yok",
        "ses ver bakalım",
        "lan bi bak",
        "hihi",
        "ağlıyo musun",
        "ne oldu kaçıyo musun"
    };

    /** Genel sohbet: korku ve gerilim. Kişisel isim gerektirmez. */
    private static final String[] GENEL_METIN = {
        "Arkanda biri var...",
        "Seni izliyorum.",
        "Yalnız değilsin.",
        "Kaçamazsın.",
        "Işıkları söndürme...",
        "Bu gece uyuyamayacaksın.",
        "Yatağa girdiğinde kapı aralanacak. Bunu biliyorsun, değil mi?",
        "Ağaçların arasında bir şey sayıyor. Her seferinde bir fazla.",
        "Sesin karanlıkta çok güzel çıkıyor.",
        "Neden bağırmıyorsun? Korkmuyor musun?",
        "Çimlerde ayak izleri var. Sen yürümedin.",
        "Yere düşen o eşya senin değil. Yine de bakmadın.",
        "Gökyüzüne bakma. Orada da bir gözüm var.",
        "Dün gece bahçende duruyordum. Fark etmedin.",
        "Sana bir sır vereyim: ben buradan hiç gitmedim.",
        "Son bir kez döndün. Ama ben hep oradaydım.",
        "Bir şeyi unutuyorsun: neden hâlâ buradasın?",
        "Meşaleler sönünce yanında kimin durduğunu bilemezsin.",
        "Derin bir nefes al. Ben de nefes alıyorum... tam arkanda.",
        "Kapıyı kilitlemiştin, değil mi? Kilidi ben açmadım. Sen açtın.",
        "Su sesine dikkat et. Altında bir şey konuşuyor.",
        "Kulağına eğildim. Duydun mu?",
        "Gece uzun. Benim için değil, senin için.",
        "Bir yerde yanlış giden bir şey var ve sen hâlâ fark etmedin.",
        "Uykuda da izliyorum.",
        "Sabah olduğunda yine buradayım. Her sabah.",
        "Yukarı bakma, aşağıdan bakıyorum.",
        "Bu bölgeyi yıllardır biliyorum. Sen ise yeni geldin.",
        "Kaybolduğunu düşünüyorsun. Hayır, sen buraya çağrıldın.",
        "Elindeki o şey seni koruyacak sanıyorsun. Sanıyorsun.",
        "Bir adım daha at. Hangi tarafa döndüğünü göreceğim.",
        "Ses çıkarmadan yaklaşmayı öğrendim. Sen de öğrenirsin.",
        "Yanında yürüyen gölgenin boyu neden değişiyor?",
        "Kaç kapıyı kapattın? Her birinin arkasında ben vardım.",
        "Gece yarısı pencerene geldim. Perdeyi açmadın.",
        "Kamp ateşin sönecek. Bekle.",
        "Köyde kimse sana bir şey söylemedi, değil mi? Çünkü onlar da bilmiyor.",
        "Sesim hep aynı yerden geliyor. Ben hiç hareket etmiyorum.",
        "Ellerin titriyor. Görmediğimi sanma, hissediyorum.",
        "Bu oyunda kazanmanın bir yolu var. Ama henüz buna hazır değilsin.",
        "Ağaç kökleri bile benden korkuyor.",
        "Bir kayıt daha bulursan orada beni göreceksin.",
        "Sakin olmaya çalışıyorsun ama kalbin hızlı atıyor. Duyuyorum.",
        "Mağaralara inmek iyi bir fikir değildi.",
        "Yere bakma. Oradan bir şey yukarı çıkıyor.",
        "Koşmaya başlarsan takip etmeyi bırakmam.",
        "Bu kadar yakından bakmak için çok geç değil mi?",
        "Bir duvar koydun, ama duvar arkamda mı yoksa önümde mi?",
        "Haritana bak. Bir nokta eksik. O nokta benim.",
        "Gözlerini kapat ve say. Ben de sayıyorum.",
        "Beni görmek için bana bakmak zorunda değilsin. Ben zaten sana bakıyorum.",
        "Ateşin kokusu hoş. Ama benim kokumu almadın.",
        "Dünyanın ışığı senden önce bana ulaşıyor.",
        "Bir yerlerde seni bekleyen birinin sesi var. Bu bendim.",
        "Uzaklaş. Yapamayacağını biliyorum.",
        "Sahte bir gülümsemeyle yürüyorsun. Gördüm.",
        "Tek başına gezmek zor, değil mi?",
        "Beni dinlemeyi bırak. Sonra yalnız kalırsın.",
        "Sonunu biliyorum ama sana söylemeyeceğim.",
        "Neden tam bu anda arkana baktın?",
        "Bu dünyayı yapan şey sensin. Ben sadece içinde yürüyorum.",
        "Su yüzüne baktın mı? Yansımanda bir fazlalık vardı.",
        "Yakında bir kapı çalacak. Açma.",
        "Bir sürü ses duyuyorsun ama hiçbiri senin değil.",
        "Kaç gün kaldın, sayıyorsun. Bu gece daha uzun.",
        "Yanında kalacağım. Hep.",
        "Tarlada yürürken sana eşlik ettiğimi fark ettin mi?",
        "Yeterince karanlıkta kalırsan, sesin bana benzemeye başlar."
    };

    /** Kişisel sohbet: hedef oyuncunun adı %s yerine yazılır. Yalnızca kişisel şakalar açıkken. */
    private static final String[] ISIMLI_METIN = {
        "%s... seni görüyorum.",
        "%s, arkana bakma.",
        "Neden hâlâ buradasın, %s?",
        "%s, yalnız değilsin.",
        "%s, sesimi duydun mu?",
        "%s, kapıyı kapattın mı? Ben açmadım.",
        "%s, bunu sen seçtin. Hatırlamıyor musun?",
        "%s, gece bitmeyecek.",
        "%s... ben de bir zamanlar senin gibiydim.",
        "%s, sana bir sır vereyim: ben burada doğmadım.",
        "%s, seninle konuşmak güzel.",
        "%s, kalbinin ritmi bana çok tanıdık geliyor.",
        "%s, bir sonraki adımında dikkatli ol.",
        "%s, bu dünyada kimse seni duymuyor. Ben duyuyorum.",
        "%s, yanılıyorsun. Ben bu yerde yıllardır varım.",
        "%s, bana tekrar bak. Bu sefer kaçma.",
        "%s, benim adımı hatırlayacaksın.",
        "%s, bu gece sana bir şey göstereceğim.",
        "%s, çok uzun süredir bu dünyadasın. Biliyorum.",
        "%s, sen olmasaydın ben de olmazdım.",
        "%s, korkman normal. Ben de korkardım.",
        "%s, kapının arkasında duruyorum.",
        "%s... o ses senin kendi sesin, değil mi?",
        "%s, kayıtlarımı okudun mu? Hepsini okuman lazım.",
        "%s, yeterince uzun bakarsan bana benzeyeceksin.",
        "%s, saat gece yarısını geçti. Hâlâ ayrılmadın.",
        "%s, çimlerin arasında bir şey var. Ona dokunma.",
        "%s, benim yüzüm karanlıkta daha net görünür.",
        "%s, bu oyunu bitirmek istiyor musun? Bunun bir yolu var.",
        "%s, geri dönemezsin. Dönmen bile gerekmiyor.",
        "%s, neden bu kadar sessizsin? Biraz konuş.",
        "%s... adını birine söylediğinde o kişi de gelir.",
        "dogukan gotunu skm",
        "dogukanion",
        "dogukann",
        "dogukan ağlaa",
        "dogukan korkuyo musun",
        "dogukan ses ver",
        "dogukan kaçma",
        "dogukan sen bana bakamıyosun",
        "dogukan bu gece uyuyamıcaksın",
        "dogukan çok korkak",
        "hahaha dogukan yine kaçtı",
        "ne ayağın titriyo dogukan"
    };

    /** Hikâye sohbeti: en az bir kayıt bulunduktan sonra. */
    private static final String[] HIKAYE_METIN = {
        "Kayıtlarımı okudun mu? Okumadıysan bir sonrakini bul.",
        "Bir zamanlar flawer adında biriydim. Sonra insan olmayı bıraktım.",
        "Flawer benim adım. Kimse hatırlamıyor, ama sen hatırlayacaksın.",
        "Beni yenebileceğini düşünüyor musun? Düşünme, bil.",
        "Kayıt sayın artıyor. Bu senin için iyi değil.",
        "Notlar bana bir yol gösteriyor. Ama o yol karanlığa çıkıyor.",
        "Her kayıt bulduğunda ben biraz daha gerçek oluyorum.",
        "Bir kayıt daha bulursan sana bir sır vereceğim.",
        "Hangi cümle seni en çok korkuttu? Söyle bana.",
        "Benim gibi olanları kimse yalnız bırakmaz. Buna ne dersin?",
        "Kayıtları bir arada okursan hikâyenin sonunu görürsün.",
        "Flawer'ı yenmek istiyorsan önce beni tanımalısın.",
        "Sakin ol. Kayıtlar sana zarar vermez. Ben verebilirim.",
        "Adımı okuduğunda kalbin daha hızlı attı. Bunu fark ettim.",
        "Kayıtları birine göstermeye çalıştın mı? Kimse inanmaz.",
        "Kayıtta yazanı hatırlıyor musun? Ben hatırlıyorum.",
        "Tarlanın sonundaki eski ev hâlâ orada, değil mi? Oraya gitme.",
        "Bu hikâye bitmedi. Sadece sen yarıda bıraktın.",
        "Bir zamanlar bu dünyanın koruyucusuydum. Sonra yalan söyledim.",
        "Kayıt numaralarını say. Her sayı bir kapıyı aralıyor.",
        "Notları okuyunca fark etmiş olmalısın: hepsi aynı yerden yazılmış.",
        "Benden kaçmak yerine kayıtlarımı bul. Belki o zaman beni anlarsın.",
        "Gerçek adım flawer. Bunu sana kimse söylemedi, çünkü kimse bilmiyor.",
        "Yanında haç taşıyorsan iyi bir fikir. Ama bu sefer yetmeyecek.",
        "Altı kayıt beni anlatıyor. Eksik parçayı sen tamamlayacaksın."
    };

    /** Tüm kayıtlar bulunduktan sonra, flawer gece geldiğinde. */
    private static final String[] FINAL_METIN = {
        "Bekledim. Sabırlıydım. Şimdi sıra sende.",
        "Flawer geliyor. Yüzüme bakmak istiyorsan hazır ol.",
        "Beni yenmek istiyorsan yaklaş.",
        "Bu sefer kaçamazsın. Ya beni yenersin, ya ben seni.",
        "Kayıtlar tamam. Hikâye sonunda bana ulaştı.",
        "Yüzümü gördün. Peki kılıcın hazır mı?",
        "Ölümsüz değilim. Bunu sadece sen bilmiyordun.",
        "Son kez soruyorum: hâlâ burada mısın?",
        "Beni yenersen sessizlik gelir. Yenemezsen sen de sessizliğe karışırsın.",
        "Haç da kılıç da sana yardım etmez. Sadece cesaretin yeter.",
        "Bu gece sonunu bulacağız."
    };

    private static final String[] FINAL_GIRIS_METIN = {
        "Tüm kayıtları buldun. Artık gelebilirim.",
        "Altı kayıt. Altı parça. Şimdi tamamlanıyor."
    };

    private static final String[] KAYIT_METIN = {
        "Bu kayıt benim.",
        "Bir parça daha aldın. Biliyorum.",
        "Okudun mu? Güzel. Bir sonrakini bul.",
        "Her kayıt beni biraz daha gerçek yapıyor.",
        "Kağıdı okurken elin titriyordu, değil mi?"
    };

    private static final String[] HAC_METIN = {
        "Haç beni geri itti. Şimdilik.",
        "Bu sefer kurtuldun. Bir dahakine kurtulamayabilirsin.",
        "Kutsal bir şey var üzerinde. Yine de geleceğim.",
        "Haç yandı. Sesini duydum."
    };

    private static final String[] PUSKUR_METIN = {
        "Haç beni geri püskürttü.",
        "Dur... bu ne?",
        "Kutsal bir şey... bu kadar yakın olamazdın."
    };

    private static final String[] SALDIRI_METIN = {
        "...seni duydum.",
        "Yakınım, duyuyor musun?",
        "Kolay değil mi? Bir adım daha.",
        "Nefesini tuttun. Ben de öyle."
    };

    private static final String[] FINAL_OLUM_METIN = {
        "Hayır... bu mümkün değil.",
        "Sessizlik.",
        "Kayıtlar kapanıyor. Flawer gitti.",
        "...bir daha bakma."
    };

    private static final String[][] HAVUZ = {
        GENEL_METIN, ISIMLI_METIN, HIKAYE_METIN, FINAL_METIN, HAC_METIN,
        PUSKUR_METIN, SALDIRI_METIN, KAYIT_METIN, FINAL_GIRIS_METIN, FINAL_OLUM_METIN,
        RAGE_METIN, { PRE_JUMP_METIN }, CEVAP_METIN
    };

    /** Her havuz için karıştırılmış sıra: bir cümle, havuz bitene kadar tekrar etmez. */
    private static final Map<Integer, ArrayDeque<Integer>> DESTE = new HashMap<>();

    private Flawer() {}

    /** Sohbette flawer adına bir satır yazar. */
    static void konus(ServerPlayer p, String metin) {
        p.sendSystemMessage(Component.literal("<" + AD + "> " + metin));
    }

    static boolean yenildi(ServerPlayer p) {
        return p.getPersistentData().getBoolean(YENILDI_ETIKET);
    }

    /** Rastgele bir sohbet satırı. Hikâye ilerledikçe ve kişisel moddayken havuz değişir. */
    static void mesaj(ServerPlayer p, RandomSource r) {
        if (yenildi(p)) return;
        int no;
        if (Notlar.hepsiBulundu(p) && r.nextFloat() < 0.6f) {
            no = FINAL;
        } else if (Notlar.bulunan(p) != 0 && r.nextFloat() < 0.3f) {
            no = HIKAYE;
        } else if (Config.KISISEL_SAKALAR.get() && r.nextFloat() < 0.4f) {
            no = ISIMLI;
        } else if (r.nextFloat() < 0.5f) {
            no = RAGE;
        } else {
            no = GENEL;
        }
        konus(p, sec(r, no).replace("%s", Config.HEDEF_ISIM.get()));
    }

    /** Jumpscare'den hemen önce: "ARKANDAYIM" satırı. Jumpscare bu satırdan birkaç saniye sonra gelir. */
    static void jumpscareOncesi(ServerPlayer p) {
        konus(p, PRE_JUMP_METIN);
    }

    /** Oyuncu sohbet ettiğinde: yarım saniye sonra "banamı diyorsun?" (sıklık sınırlı). */
    static void sohbetCevabi(ServerPlayer p, PlayerState st, long zaman) {
        if (yenildi(p) || zaman < st.sohbetCevapZaman) return;
        if (p.getRandom().nextFloat() > 0.5f) return;
        st.sohbetCevapZaman = zaman + 15L * 20L;
        st.planliMetin = sec(p.getRandom(), CEVAP);
        st.planliZaman = zaman + 20L;
    }

    /** Belirli bir tepki havuzundan bir satır (yenilmişse sessiz kalır). */
    static void tepki(ServerPlayer p, RandomSource r, int no) {
        if (yenildi(p)) return;
        konus(p, sec(r, no));
    }

    /** Bir kayıt bulununca: 6/6 ise son hazırlık, değilse kısa bir yorum. */
    static void kayitBulundu(ServerPlayer p, int mask) {
        RandomSource r = p.getRandom();
        tepki(p, r, mask == Notlar.HEPSI ? FINAL_GIRIS : KAYIT);
    }

    /** Oyuncu flawer'ı yendi: kalıcı kayıt, tab'dan çıkarma, sessizlik ve rahatlama. */
    static void yendi(ServerPlayer p, PlayerState st) {
        p.getPersistentData().putBoolean(YENILDI_ETIKET, true);
        konus(p, sec(p.getRandom(), FINAL_OLUM));
        p.sendSystemMessage(Component.literal("Hikâye tamamlandı.").withStyle(ChatFormatting.GRAY));
        sekmedenCikar(p);
        Mekan.cikisIste(p);
        Net.ses(p, ModRegistry.ZIL.get(), 0f, 1.5f, 1.0f, 0.7f);
        Net.ses(p, ModRegistry.CAM_CATLAMA.get(), 0f, 2f, 1.0f, 0.9f);
        if (st != null) {
            st.fisId = null;
            st.korku = Math.max(0f, st.korku - 40f);
            st.rahatlamaBitis = p.serverLevel().getGameTime() + Olaylar.RAHATLAMA_TICK;
            Net.korku(p, st.korku);
        }
    }

    /** Oyuncunun Tab listesine "flawer" adlı sahte bir oyuncu ekler. */
    static void sekmeyeEkle(ServerPlayer p) {
        if (yenildi(p)) return;
        ServerPlayer sahte = profil(p.serverLevel());
        List<ServerPlayer> liste = new ArrayList<>();
        liste.add(sahte);
        p.connection.send(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(liste));
    }

    /** Tab listesinden flawer'ı çıkarır. */
    static void sekmedenCikar(ServerPlayer p) {
        List<UUID> liste = new ArrayList<>();
        liste.add(ID);
        p.connection.send(new ClientboundPlayerInfoRemovePacket(liste));
    }

    private static ServerPlayer profil(ServerLevel level) {
        return FakePlayerFactory.get(level, new GameProfile(ID, AD));
    }

    private static String sec(RandomSource r, int no) {
        String[] h = HAVUZ[no];
        ArrayDeque<Integer> d = DESTE.computeIfAbsent(no, k -> new ArrayDeque<>());
        if (d.isEmpty()) {
            List<Integer> l = new ArrayList<>();
            for (int i = 0; i < h.length; i++) l.add(i);
            Collections.shuffle(l, new Random(r.nextLong()));
            d.addAll(l);
        }
        return h[d.poll()];
    }
}
