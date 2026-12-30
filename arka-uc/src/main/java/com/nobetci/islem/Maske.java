package com.nobetci.islem;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Maskeleme katmanı: dil modeline gitmeden önce kullanıcı adı, sunucu, IP ve e-postayı takma adla
 * değiştirir; gelen cevapta gerçek değerleri geri koyar. Eşleme tablosu dışarı hiç çıkmaz.
 */
public class Maske {
    private static final Pattern EPOSTA = Pattern.compile("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+");
    private static final Pattern IP = Pattern.compile("\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b");
    private final Map<String, String> tablo = new LinkedHashMap<>();

    public Maske ekle(String gercek, String etiket) {
        if (gercek != null && !gercek.isBlank()) takmaAd(gercek, etiket);
        return this;
    }

    private String takmaAd(String gercek, String etiket) {
        return tablo.computeIfAbsent(gercek, k ->
                etiket + "_" + (1 + tablo.values().stream().filter(v -> v.startsWith(etiket + "_")).count()));
    }

    public String uygula(String metin) {
        metin = EPOSTA.matcher(metin).replaceAll(m -> takmaAd(m.group(), "EPOSTA"));
        metin = IP.matcher(metin).replaceAll(m -> takmaAd(m.group(), "IP"));
        // Uzun değerler önce: "murat.y" değiştirilmeden "murat" değişmesin.
        for (var e : tablo.entrySet().stream()
                .sorted((a, b) -> b.getKey().length() - a.getKey().length()).toList())
            metin = metin.replaceAll("(?<![\\p{L}\\d_])" + Pattern.quote(e.getKey()) + "(?![\\p{L}\\d_])", e.getValue());
        return metin;
    }

    public String geriAl(String metin) {
        for (var e : tablo.entrySet())
            metin = metin.replaceAll("\\b" + e.getValue() + "\\b", java.util.regex.Matcher.quoteReplacement(e.getKey()));
        return metin;
    }
}
