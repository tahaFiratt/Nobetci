package com.nobetci.islem;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/** Panodaki "canlı akış": uyarının hangi aşamalardan geçtiğini gösteren son 40 satır. */
@Component
public class Akis {
    public record Satir(long no, Instant zaman, String asama, String metin) {}

    private final List<Satir> satirlar = new ArrayList<>();
    private long sayac;

    public synchronized void yaz(String asama, String metin) {
        satirlar.add(new Satir(++sayac, Instant.now(), asama, metin));
        if (satirlar.size() > 40) satirlar.remove(0);
    }
    public synchronized List<Satir> hepsi() { return List.copyOf(satirlar); }
    public synchronized void temizle() { satirlar.clear(); }
}
