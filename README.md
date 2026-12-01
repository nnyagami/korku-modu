# Korku Modu 1.3.0 (Minecraft 1.20.1 · Forge 47.3.0)

Gece gerilim döngüsüyle çalışan bir korku modu. Korku yavaş yavaş tırmanır, sert bir jumpscare
ile zirveye çıkar, ardından kısa bir rahatlama gelir ve gerilim yeniden başlar.

## Gerilim döngüsü

1. **Yükseliş:** Geceleri ve karanlıkta korku artar. Gözetleyici yakınsa artış hızlanır.
   Gündüz ve aydınlıkta korku azalır.
2. **Tırmanma:** Korku 35'i geçince sahte alarmlar (sert bir çarpma, ardından sessizlik) başlar.
   Yaklaşan adımlar, arkadan fısıltılar ve meşale düşmeleri gelir.
3. **Zirve (jumpscare):** Korku `minKorku` eşiğine ulaşınca ve bekleme süresi dolunca jumpscare
   gelir. Tam ekran 1 saniyelik görsel ve arkadan çığlık.
4. **Rahatlama:** Jumpscare sonrası korku 30 puan düşer ve 90 saniye boyunca olay gelmez
   (sadece ortam sesleri). Sonra gerilim yeniden tırmanır.

## Özellikler

- **Fısıldayan (yeni):** Karanlıkta sana süzülür, ışıkta (meşale, fener) geri çekilir. 2 bloktan
  yakına gelirse saldırır: 1 kalp hasar, kısa körlük ve korku artışı. 2 dakika sonra kaybolur.
- **Koruyucu Haç (yeni):** Altın külçe + çubukla yapılır (tarif: `G_G` / `GSG` / `_G_`). Envanterde iken
  korkuyu yavaşlatır; bir jumpscare'i veya Fısıldayan saldırısını engeller.
- **Zorluk:** `genel.zorluk` (1 kolay, 2 orta, 3 zor).
- **Kayıt notları:** Geceleri yere 6 parçalık bir hikâyenin notu düşer. Sağ tıklayıp okuyabilirsin,
  her yeni not zil sesiyle ilerlemeyi gösterir. İlerleme oyuncuya özeldir ve kayıtta saklanır.
- **Özel sesler:** Fısıltı, uğultu, kalp atışı, çarpma ve zil sesleri moda özeldir.
- **Sis:** Korku yükseldikçe görüş mesafesi kısalır.
- **Korku barı ve kenar nabzı:** Ekranın sol altında bir bar var. Korku arttıkça kenarlar
  kararır ve kalp atışı gibi nabız atar; nabız hızı korkuyla birlikte artar.
- **Gözetleyici:** Açık havada, arkandan 28 blok uzakta doğar. Bakmadığında yaklaşır,
  baktığında donar. Uzun süre bakılırsa kaybolur; çok yaklaşırsa jumpscare yapar.
- **Ortam sesleri:** Her oyuncunun kendi konumuna göre arkadan veya yandan gelir (sadece o duyar).
- **Çok oyunculu uyumlu:** Korku durumu, gözetleyici ve jumpscare zamanlaması her oyuncu için ayrıdır.
- **Kişisel şakalar (isteğe bağlı):** flawer adlı sahte oyuncunun sohbet mesajları, isme özel şakalar ve sahte "ayrıldı"
  mesajı. Çok nadir.

## Ayarlar

İlk çalıştırmadan sonra `config/korkumodu-common.toml` dosyası oluşur:

| Ayar | Varsayılan | Açıklama |
|---|---|---|
| `genel.hedefIsim` | `Doğukan` | Kişisel şakalarda kullanılan isim |
| `genel.yogunluk` | `1.0` | Genel olay yoğunluğu (0.25–3.0) |
| `genel.kisiselSakalar` | `true` | Hedefin adıyla flawer mesajları, sahte "ayrıldı" |
| `jumpscare.sans` | `0.003` | Geceleri her kontrolde jumpscare ihtimali (eşik aşılınca) |
| `jumpscare.beklemeDakika` | `10` | İki jumpscare arası minimum bekleme |
| `jumpscare.minKorku` | `50` | Jumpscare için gereken minimum korku (0–100) |
| `ozellikler.gozetleyici` | `true` | Gözetleyici açık mı |
| `ozellikler.isikSondurme` | `true` | Meşale düşürme açık mı |
| `ozellikler.korkuHud` | `true` | Korku barı ve kenar nabzı (sadece istemci) |
| `ozellikler.sis` | `true` | Korku arttıkça sis (sadece istemci) |
| `ozellikler.kayitNotlari` | `true` | Toplanabilir kayıt notları |
| `ozellikler.fisildayan` | `true` | Fısıldayan yaratığı |
| `genel.zorluk` | `2` | 1 kolay, 2 orta, 3 zor |

## Değişiklikler

Sürüm geçmişi için `CHANGELOG.md` dosyasına bakın.

## Kurulum

1. Forge 1.20.1 (47.3.0) kur.
2. `korkumodu-1.3.0.jar` dosyasını `.minecraft/mods` klasörüne at.
3. Çok oyunculu oynanacaksa mod hem sunucuda hem istemcide kurulu olmalı (jumpscare paketi için).

## Derleme

```
gradle build
```

Çıktı: `build/libs/korkumodu-1.3.0.jar`. GitHub Actions workflow'u her push'ta jar'ı
`KorkuModu-jar` artifact'ı olarak üretir. Derleme hata verirse hata satırları workflow
çalışmasının annotation'larında görünür.

## Notlar

- Meşale düşürme dünyayı değiştirir; istemiyorsan `ozellikler.isikSondurme = false` yap.
- Olaylar gece saatlerinde (Minecraft saati 13000–23000) çalışır.
- Gerilim değerleri (eşikler, süreler, olasılıklar) oyun içi testle ayarlanmalıdır; bu sürüm
  derleme doğrulamasından geçti ama oyunda henüz test edilmedi.


## Mekanlar (hikâye)
Oyuncu rastgele anlarda (uyanınca, mağarada, gezerken, jumpscare'den sonra) Nether'daki devasa, kapalı ve döngüsel bir odaya ışınlanır. Geçiş yükleme ekranı gösterir.
Her odada bir kayıt notu vardır. Notu alınca oyuncu uyanır ve eve döner. Altı kayıt bulununca son odada flawer ile yüzleşme başlar.
Odalarda bembeyaz, zarar vermeyen Bakan'lar bulunabilir. Ayar: `ozellikler.mekanlar`.
