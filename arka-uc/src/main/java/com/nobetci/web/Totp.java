package com.nobetci.web;

import java.nio.ByteBuffer;
import java.security.MessageDigest;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Doğrulama uygulamalarının ürettiği 6 haneli kod (RFC 6238). */
public final class Totp {
    private Totp() {}

    public static boolean dogru(String anahtar, String kod, long saniye) {
        if (kod == null || !kod.matches("\\d{6}")) return false;
        for (int kayma = -1; kayma <= 1; kayma++) // saat farkına karşı ±30 saniye
            if (MessageDigest.isEqual(uret(anahtar, saniye / 30 + kayma).getBytes(), kod.getBytes())) return true;
        return false;
    }

    static String uret(String anahtar, long adim) {
        try {
            Mac m = Mac.getInstance("HmacSHA1");
            m.init(new SecretKeySpec(base32(anahtar), "HmacSHA1"));
            byte[] h = m.doFinal(ByteBuffer.allocate(8).putLong(adim).array());
            int k = h[h.length - 1] & 0xf;
            int sayi = ByteBuffer.wrap(h, k, 4).getInt() & 0x7fffffff;
            return String.format("%06d", sayi % 1_000_000);
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    private static byte[] base32(String s) {
        s = s.replaceAll("[\\s=]", "").toUpperCase(java.util.Locale.ROOT);
        ByteBuffer b = ByteBuffer.allocate(s.length() * 5 / 8);
        int tampon = 0, bit = 0;
        for (char c : s.toCharArray()) {
            int d = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567".indexOf(c);
            if (d < 0) throw new IllegalArgumentException("TOTP anahtarı geçersiz");
            tampon = tampon << 5 | d; bit += 5;
            if (bit >= 8) { bit -= 8; b.put((byte) (tampon >> bit)); }
        }
        return b.array();
    }
}
