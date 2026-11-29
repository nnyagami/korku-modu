# Korku Modu (Minecraft 1.20.1 · Forge 47.3.0)

Gerilim odaklı bir korku modu. Geceleri gerçekçi ortam sesleri, arkandan yaklaşan adımlar,
gözetleyici ve nadir ama sert jumpscare'ler ile çalışır.

## Özellikler

- **Korku seviyesi (0–100):** Gece, karanlık ve gözetleyici yakınlığı korkuyu artırır; gündüz
  ve aydınlık azaltır. Ekranın sol altında bir bar, yükseldikçe kenarlar kararır.
- **Ortam sesleri:** Geceleri sık, gündüz nadir. Ses her oyuncunun kendi konumuna göre
  arkadan ya da yandan gelir (sadece o oyuncu duyar).
- **Yaklaşan adımlar:** Arkandan yavaşça yaklaşan adımlar, sonra kapının kapanması.
- **Fısıltı:** Arkadan kısık bir uğultu.
- **Düşen meşaleler:** Yakındaki meşaleler rastgele düşer (oyuncu alabilir).
- **Gözetleyici:** Açık havada, arkandan 28 blok uzakta doğar. Bakmadığında yaklaşır,
  baktığında donar. Uzun süre bakılırsa kaybolur; çok yaklaşırsa jumpscare yapar.
- **Jumpscare:** Tam ekran 1 saniyelik görsel + arkadan yüksek çığlık. Çok nadir; iki
  jumpscare arasında varsayılan 10 dakika bekleme vardır.
- **Kişisel şakalar (isteğe bağlı):** İsme özel mesajlar, sahte Herobrine ve sahte
  "ayrıldı" mesajı. Çok nadir.
- **Çok oyunculu uyumlu:** Her oyuncunun korku durumu, gözetleyicisi ve jumpscare zamanlaması ayrıdır.

## Ayarlar

İlk çalıştırmadan sonra `config/korkumodu-common.toml` dosyası oluşur:

| Ayar | Varsayılan | Açıklama |
|---|---|---|
| `genel.hedefIsim` | `Doğukan` | Kişisel şakalarda kullanılan isim |
| `genel.yogunluk` | `1.0` | Genel olay yoğunluğu (0.25–3.0) |
| `genel.kisiselSakalar` | `true` | İsme özel mesajlar ve sahte Herobrine |
| `jumpscare.sans` | `0.003` | Geceleri her kontrolde jumpscare ihtimali |
| `jumpscare.beklemeDakika` | `10` | İki jumpscare arası minimum bekleme |
| `ozellikler.gozetleyici` | `true` | Gözetleyici açık mı |
| `ozellikler.isikSondurme` | `true` | Meşale düşürme açık mı |
| `ozellikler.korkuHud` | `true` | Korku barı ve kenar kararması (sadece istemci) |

## Kurulum

1. Forge 1.20.1 (47.3.0) kur.
2. `korkumodu-1.0.0.jar` dosyasını `.minecraft/mods` klasörüne at.
3. Çok oyunculu oynanacaksa mod hem sunucuda hem istemcide kurulu olmalı.

## Derleme

```
gradle build
```

Çıktı: `build/libs/korkumodu-1.0.0.jar`. GitHub Actions workflow'u her push'ta jar'ı artifact
olarak üretir.

## Notlar

- Meşale düşürme dünyayı değiştirir; istemiyorsan `ozellikler.isikSondurme = false` yap.
- Gözetleyici ve olaylar gece saatlerinde (Minecraft saati 13000–23000) çalışır.
