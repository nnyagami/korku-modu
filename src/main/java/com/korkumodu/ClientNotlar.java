package com.korkumodu;

/** Sadece istemci: sunucudan gelen kayıt ilerlemesinin (bit maskesi) son hali. */
public final class ClientNotlar {

    private static volatile int mask = 0;

    private ClientNotlar() {}

    public static void setMask(int yeni) {
        mask = yeni;
    }

    public static int getMask() {
        return mask;
    }
}
