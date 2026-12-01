package com.korkumodu;

import java.util.UUID;

/** Her oyuncunun kendi korku durumu (çok oyunculu için ayrı). */
final class PlayerState {

    /** Korku seviyesi: 0 (sakin) - 100 (panik). */
    float korku = 0f;

    /** Bu oyuncunun gözetleyicisi (yoksa null). */
    UUID golgeId = null;
    int bakmaSayaci = 0;

    /** Bu oyuncunun Fısıldayan'ı (yoksa null), doğduğu zaman ve bir sonraki doğuş için bekleme bitişi. */
    UUID fisId = null;
    long fisSure = 0L;
    long fisBekleme = 0L;

    /** Son jumpscare'in oyun zamanı (tick). */
    long sonJumpscare = -1000000L;

    /** Jumpscare sonrası rahatlama döneminin bitiş zamanı (tick). Bu süre boyunca korku olayı yok. */
    long rahatlamaBitis = 0L;

    /** Bu oyuncunun kırkayağı (yoksa null), doğduğu zaman, bir sonraki doğuş bekleme bitişi ve ses sayacı. */
    UUID kirkId = null;
    long kirkSure = 0L;
    long kirkBekleme = 0L;
    int kirkSes = 0;
    long kirkSaldiri = 0L;

    /** Fısıldayan'ın ses sayacı (tick, 5'er artar): 3 saniyelik mp3 çağrısı ve ayak sesleri için. */
    int fisSes = 0;

    /** Yaklaşan adımlar dizisi. */
    int adimKalan = 0;
    long adimSonraki = 0L;
    float adimMesafe = 0f;
    float adimAci = 0f;

    /** Korku değerini istemciye ne sıklıkla göndereceğimizin sayacı. */
    int senkron = 0;

    /** Fısıldayan'ın son saldırı zamanı (sonraki saldırı için bekleme). */
    long fisSaldiri = 0L;

    /** Gecikmeli jumpscare: "ARKANDAYIM" satırından sonra, belirtilen tick'te ve turda gösterilir (0 = yok). */
    long bekleyenJumpscare = 0L;
    int bekleyenJumpscareTur = 0;

    /** Zamanlanmış sohbet satırı (ör. oyuncu yazınca gelen cevap). Null değilse planliZaman'da yazılır. */
    String planliMetin = null;
    long planliZaman = 0L;

    /** Son sohbet cevabının zamanı (sıklık sınırı için). */
    long sohbetCevapZaman = 0L;

    /** Mekan ziyaretleri: sonraki ziyaret için bekleme bitişi, uyanma ve jumpscare tetikleyicileri. */
    long mekanBekleme = 0L;
    boolean uyandi = false;
    boolean onceUyuyordu = false;
    boolean jumpscareSonrasi = false;

    /** Final flawer'ın yüzleşme beklemesinin bitiş zamanı (tick). */
    long fisDurmaBitis = 0L;

    /** Bekleyen mekan ziyareti: oda kodu (-1 yok) ve başlama zamanı. */
    int bekleyenOda = -1;
    long bekleyenZaman = 0L;
}
