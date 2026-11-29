package com.korkumodu;

import java.util.UUID;

/** Her oyuncunun kendi korku durumu (çok oyunculu için ayrı). */
final class PlayerState {

    /** Korku seviyesi: 0 (sakin) - 100 (panik). */
    float korku = 0f;

    /** Bu oyuncunun gözetleyicisi (yoksa null). */
    UUID golgeId = null;
    int bakmaSayaci = 0;

    /** Son jumpscare'in oyun zamanı (tick). */
    long sonJumpscare = -1000000L;

    /** Jumpscare sonrası rahatlama döneminin bitiş zamanı (tick). Bu süre boyunca korku olayı yok. */
    long rahatlamaBitis = 0L;

    /** Yaklaşan adımlar dizisi. */
    int adimKalan = 0;
    long adimSonraki = 0L;
    float adimMesafe = 0f;
    float adimAci = 0f;

    /** Korku değerini istemciye ne sıklıkla göndereceğimizin sayacı. */
    int senkron = 0;
}
