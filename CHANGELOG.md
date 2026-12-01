# Değişiklik Günlüğü

## Mekanlar ve Bakan güncellemesi (1.3.0)
- **QA düzeltmeleri:** Mekan oda kodu eksikken 0 okunuyordu; bu yüzden herkes "mekanda" sayılıp dünya olayları ve mekan tetiklemeleri kapanıyordu ve normal dünyadaki oyuncular ışınlanıyordu. Düzeltildi. Final flawer yanlışlıkla silinip oyuncu final odada kilitli kalabiliyordu; düzeltildi ve yeniden doğar. Kayıt notu yerde kaybolmuyor. Oyuncu bir odada 15 dakikadan uzun kalırsa eve döner. Kayıt ekranında ilerleme sayacı "Kapat" düğmesiyle çakışmıyor. Mekanlarda kırkayak doğmaz. Odalarda sönük ruh fenerleri var.
- **6 kapalı mekan + son oda:** Oyuncu uyandığında, mağarada, gezerken veya jumpscare'den sonra dünyanın dışındaki bir odaya ışınlanır. Kapı yoktur. Her odada bir kayıt notu vardır; notu alınca oyuncu uyanır ve eve döner.
- **Ambiyans:** Her odanın kendi ses seti vardır (yatak odası, mağara, koridor, komşu evi, kuyu, ayna odası).
- **Bakan:** Bembeyaz, sabit duran, zarar vermeyen varlıklar. Yüzleri oyuncuyu takip eder.
- **Son oda:** Altı kayıt bulununca gelen flawer ile gerilimli yüzleşme. Yüzleşmeden önce 10 saniye kıpırdamadan bakar.
- **Nether'da devasa odalar:** Odalar Nether'de dikey olarak üst üste dizilir (49×12×49, son oda 65×14×65). Kenarları döngüseldir: duvara yaklaşan oyuncu karşı tarafa çıkar.
- **Yükleme ekranı:** Mekana giriş ve çıkış Nether/Overworld geçişi olduğu için vanilla yükleme ekranı çıkar. İlk ziyarette oda inşası bitene kadar oyuncu kör edici bir bekleme yaşar.
- **Ayar:** `ozellikler.mekanlar` (varsayılan true).
- Dünyaya düşen kayıt notları kaldırıldı; notlar yalnızca odalarda bulunur.

## Sohbet ve hikâye güncellemesi (1.3.0)
- **flawer:** Bütün uyarılar sohbetten gelir (`<flawer> ...`) ve Tab listesinde "flawer" görünür.
  Metin havuzu 100'den fazla cümle; tekrar etmeden sırayla seçilir.
- **Ragebait sohbeti:** "ağlaa", "sonn", "dogukann" gibi kısa, alaycı satırlar. Oyuncu yazınca bazen "banamı diyorsun?" cevabı.
- **Jumpscare öncesi uyarı:** Jumpscare'den ~1.5 saniye önce "ARKANDAYIM ARKDANDAYIM ARKANDAYIM".
- **Final:** Altı kayıt bulununca gece gelen flawer yenilebilir. Yenince hikâye biter.
- **Yeni sesler:** 14 sentezlenmiş ses (kapı, zincir, statik radyo, nefes, cam, taş, uzak kıkırtı, piyano, rüzgâr, merdiven, kulak çınlaması, kemik). Ortam ve sahte seslere eklendi.
- **HUD:** Yazı etiketleri (KORKU %, KAYIT, HAÇ) kaldırıldı; yalnız çubuklar ve ikonlar kaldı.

## 1.3.0
- **Fısıldayan:** Karanlıkta sana süzülen yeni bir gece yaratığı. Işıkta (meşale, fener) geri çekilir,
  2 bloktan yakına gelirse saldırır. 2 dakika sonra kaybolur.
- **Koruyucu Haç:** Tarifle yapılır (altın külçe + çubuk). Envanterde iken korkuyu yavaşlatır ve bir
  jumpscare ya da Fısıldayan saldırısını engeller; her engelleme dayanıklılıktan düşer.
- **Zorluk ayarı:** `genel.zorluk` (1 kolay, 2 orta, 3 zor) olay sıklığını ayarlar.
- **Yeni ayarlar:** `ozellikler.fisildayan`.
- **Yaratıcı mod sekmesi:** Kayıt notu ve Koruyucu Haç Araçlar sekmesinde.
- **Yerelleştirme:** Eşya ve yaratık adları Türkçe ve İngilizce.

## 1.2.0
- Üretilmiş özel sesler (fısıltı, uğultu, kalp atışı, çarpma, zil).
- Toplanabilir kayıt notları: 6 parçalık hikâye, oyuncuya özel ilerleme.
- Korku arttıkça sis.

## 1.1.0
- Gerilim döngüsü: korku eşiği, jumpscare sonrası rahatlama, sahte alarm.
- Kalp atışı nabzı olan kenar kararması, yumuşak geçişli korku barı.
- Jumpscare'de kırmızı flaş ve solma; gözetleyici korkuya göre hızlanır.

## 1.0.0
- İlk sürüm: gece sesleri, sahte mesajlar, gözetleyici, jumpscare.
