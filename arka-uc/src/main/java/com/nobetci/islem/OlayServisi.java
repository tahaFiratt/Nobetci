package com.nobetci.islem;

import com.fasterxml.jackson.databind.JsonNode;
import com.nobetci.Ayarlar;
import com.nobetci.baglanti.AnomaliServisi;
import com.nobetci.model.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;

/**
 * Nöbetçi'nin kalbi. Uyarı paketini alır ve sırayla: okur, tek olayda birleştirir, modele puanlatır,
 * açıklamasını yazar, gerekiyorsa IP'yi engeller ve haber verir.
 */
@Service
public class OlayServisi {
    private final Ayarlar ayarlar;
    private final Depolar.Uyarilar uyarilar;
    private final Depolar.Olaylar olaylar;
    private final Depolar.ZamanKayitlari zamanlar;
    private final AnomaliServisi anomali;
    private final Aciklayici aciklayici;
    private final MudahaleServisi mudahale;
    private final Bildirici bildirici;
    private final Akis akis;

    public OlayServisi(Ayarlar ayarlar, Depolar.Uyarilar uyarilar, Depolar.Olaylar olaylar,
                       Depolar.ZamanKayitlari zamanlar, AnomaliServisi anomali, Aciklayici aciklayici,
                       MudahaleServisi mudahale, Bildirici bildirici, Akis akis) {
        this.ayarlar = ayarlar; this.uyarilar = uyarilar; this.olaylar = olaylar; this.zamanlar = zamanlar;
        this.anomali = anomali; this.aciklayici = aciklayici; this.mudahale = mudahale;
        this.bildirici = bildirici; this.akis = akis;
    }

    /** Wazuh'tan (ya da demo senaryosundan) gelen bir paket uyarıyı işler. */
    public synchronized void isle(List<JsonNode> paket, boolean ornekVeri) {
        // Olay numarası -> olayın son hâli. Aynı olaya üç uyarı eklense de bir kez sonuçlandırılır.
        Map<Long, Olay> degisenler = new LinkedHashMap<>();
        for (JsonNode ham : paket) {
            Uyari u = oku(ham);
            if (uyarilar.existsByDisKimlik(u.disKimlik)) continue; // aynı uyarı iki kez sayılmaz
            akis.yaz("Topla", "Kayıt alındı: " + u.sunucu + " · " + u.kuralAciklama);
            Olay o = birlestir(u, ornekVeri, degisenler);
            if (o != null) degisenler.put(o.id, o);
        }
        degisenler.values().forEach(this::sonuclandir);
    }

    // ---------------------------------------------------------------- 1. Okuma
    /** Wazuh uyarı biçimindeki JSON'u kendi nesnemize çevirir. */
    Uyari oku(JsonNode ham) {
        Uyari u = new Uyari();
        JsonNode kural = ham.path("rule"), veri = ham.path("data"), win = veri.path("win").path("eventdata");
        u.disKimlik = ham.path("id").asText(UUID.randomUUID().toString());
        u.zaman = zaman(ham.path("timestamp").asText());
        u.ajanNo = ham.path("agent").path("id").asText("000");
        u.sunucu = ham.path("agent").path("name").asText("Bilinmeyen sunucu");
        u.kullanici = ilk(veri.path("dstuser"), win.path("targetUserName"), veri.path("srcuser"));
        u.kaynakIp = ilk(veri.path("srcip"), win.path("ipAddress"));
        u.ulke = ilk(ham.path("GeoLocation").path("country_name"));
        u.yurtDisi = u.ulke != null && !u.ulke.equalsIgnoreCase(ayarlar.wazuh().ulke()) && !u.ulke.equals("Türkiye");
        u.kuralNo = kural.path("id").asText("");
        u.kuralSeviye = kural.path("level").asInt();
        u.kuralAciklama = kes(kural.path("description").asText("Açıklamasız uyarı"), 500);
        u.adet = Math.max(1, kural.path("firedtimes").asInt(1));
        u.tur = tur(kural);
        u.hamKayit = kes(ham.toPrettyString(), 8000);
        return u;
    }

    private static Tur tur(JsonNode kural) {
        Set<String> g = new HashSet<>();
        kural.path("groups").forEach(x -> g.add(x.asText()));
        if (g.contains("vulnerability-detector")) return Tur.GUNCELLEME;
        if (g.contains("authentication_failed") || g.contains("authentication_failures")
                || g.contains("win_authentication_failed")) return Tur.BASARISIZ_GIRIS;
        if (g.contains("authentication_success")) return Tur.BASARILI_GIRIS;
        if (g.contains("adduser") || g.contains("account_changed")) return Tur.YENI_YONETICI;
        return Tur.DIGER;
    }

    // ---------------------------------------------------------------- 2. Birleştirme + model
    private Olay birlestir(Uyari u, boolean ornekVeri, Map<Long, Olay> degisenler) {
        Olay o = uygunOlay(u);
        if (o != null) o = degisenler.getOrDefault(o.id, o);

        AnomaliServisi.Sonuc s = null;
        if (u.tur == Tur.BASARILI_GIRIS && u.kullanici != null) {
            ZonedDateTime z = u.zaman.atZone(Aciklayici.BOLGE);
            boolean yeniIp = u.kaynakIp != null && !ozelAg(u.kaynakIp)
                    && !uyarilar.existsByKullaniciAndKaynakIpAndTur(u.kullanici, u.kaynakIp, Tur.BASARILI_GIRIS);
            s = anomali.puanla(u.kullanici, u.sunucu, z.getHour() + z.getMinute() / 60.0,
                    z.getDayOfWeek().getValue() - 1, u.yurtDisi, o == null ? 0 : o.basarisizDeneme, yeniIp);
            if (s != null) {
                u.anomaliPuani = s.puan();
                akis.yaz("Anla", "Model girişi puanladı: " + s.puan() + "/100 · " + (s.anomali() ? "olağan dışı" : "olağan"));
            } else akis.yaz("Anla", "Anomali modeline ulaşılamadı, yalnızca kurallar kullanıldı");
        }

        // Tek başına zararsız olan kayıt saklanır ama olay açmaz: "gürültü değil sinyal".
        boolean onemsiz = o == null && (u.tur == Tur.BASARILI_GIRIS ? s == null || !s.anomali()
                : u.tur == Tur.BASARISIZ_GIRIS ? u.adet < 10 && u.kuralSeviye < 10
                : u.tur == Tur.DIGER && u.kuralSeviye < 10);
        if (onemsiz) {
            uyarilar.save(u);
            akis.yaz("Anla", "Olay açılmadı: kayıt olağan görünüyor");
            return null;
        }

        if (o == null) {
            o = new Olay();
            o.ajanNo = u.ajanNo; o.sunucu = u.sunucu; o.ilkZaman = u.zaman; o.sonZaman = u.zaman;
            o.ornekVeri = ornekVeri; o.guncelleme = u.tur == Tur.GUNCELLEME;
            o.baslik = u.kuralAciklama.length() > 200 ? u.kuralAciklama.substring(0, 200) : u.kuralAciklama;
            o.onem = Onem.DUSUK;
        } else akis.yaz("Anla", "Aynı saldırının parçası, olaya eklendi: " + u.kuralAciklama);

        o.uyariSayisi++;
        if (u.zaman.isAfter(o.sonZaman)) o.sonZaman = u.zaman;
        if (u.zaman.isBefore(o.ilkZaman)) o.ilkZaman = u.zaman;
        if (o.kaynakIp == null) { o.kaynakIp = u.kaynakIp; o.ulke = u.ulke; o.yurtDisi = u.yurtDisi; }
        if (o.kullanici == null && u.tur != Tur.YENI_YONETICI) o.kullanici = u.kullanici;
        switch (u.tur) {
            case BASARISIZ_GIRIS -> o.basarisizDeneme += u.adet;
            case BASARILI_GIRIS -> o.girisBasarili = true;
            case YENI_YONETICI -> o.yeniYonetici = true;
            default -> { }
        }
        if (s != null && s.anomali()) {
            o.anomaliPuani = s.puan();
            o.anomaliGerekcesi = String.join("\n", s.gerekceler());
        }
        o.puan = puanla(o, u);
        o.onem = Onem.puandan(o.puan);
        o.baslik = baslik(o);
        o = olaylar.save(o);
        u.olayId = o.id;
        uyarilar.save(u);
        zamanlar.save(new ZamanKaydi(o.id, u.zaman, satir(u)));
        return o;
    }

    /** Aynı sunucuda, yakın zamanda, IP'si ya da hesabı çelişmeyen açık olayı bulur. */
    private Olay uygunOlay(Uyari u) {
        if (u.tur == Tur.GUNCELLEME) return olaylar.findByAcikTrueAndGuncellemeTrue().stream().findFirst().orElse(null);
        Duration pencere = Duration.ofMinutes(ayarlar.birlestirmeDakika());
        return olaylar.findByAcikTrueAndSunucu(u.sunucu).stream()
                .filter(o -> !o.guncelleme)
                .filter(o -> Duration.between(o.sonZaman, u.zaman).abs().compareTo(pencere) <= 0)
                .filter(o -> u.kaynakIp == null || o.kaynakIp == null || u.kaynakIp.equals(o.kaynakIp))
                .findFirst().orElse(null);
    }

    /** Önem puanı: kuralların verdiği puan + modelin katkısı (en çok 30). */
    private int puanla(Olay o, Uyari son) {
        if (o.guncelleme) return 20;
        int p = 0;
        if (o.basarisizDeneme >= ayarlar.otomatikEngelEsigi()) p += 55;
        else if (o.basarisizDeneme > 0) p += 35;
        if (o.girisBasarili) p += o.basarisizDeneme >= 10 ? 30 : 40;
        if (o.yeniYonetici) p += p == 0 ? 40 : 10;
        if (o.anomaliPuani != null) p += o.anomaliPuani * 30 / 100;
        if (p == 0) p = son.kuralSeviye * 6;
        return Math.max(o.puan, Math.min(100, p));
    }

    private static String baslik(Olay o) {
        if (o.guncelleme) return o.uyariSayisi + " bilgisayarda güncelleme eksik";
        String nereden = o.yurtDisi ? "yurt dışı girişi" : "şüpheli giriş";
        if (o.girisBasarili) return o.sunucu + ": " + nereden;
        if (o.basarisizDeneme > 0) return o.sunucu + ": parola denemesi";
        if (o.yeniYonetici) return o.sunucu + ": yeni yönetici hesabı";
        return o.baslik;
    }

    private static String satir(Uyari u) {
        String yer = u.kaynakIp == null ? "" : " · " + u.kaynakIp + (u.yurtDisi ? " (" + u.ulke + ")" : "");
        return switch (u.tur) {
            case BASARISIZ_GIRIS -> u.adet + " başarısız parola denemesi" + yer;
            case BASARILI_GIRIS -> "Başarılı giriş: " + u.kullanici + yer;
            case YENI_YONETICI -> "Yeni yerel yönetici hesabı açıldı: " + u.kullanici;
            case GUNCELLEME -> u.sunucu + ": güncelleme eksik";
            case DIGER -> u.kuralAciklama;
        };
    }

    // ---------------------------------------------------------------- 3. Açıklama, müdahale, bildirim
    private void sonuclandir(Olay o) {
        aciklayici.hazirAciklama(o);
        o = olaylar.save(o);
        if (o.uyariSayisi > 1 && !o.guncelleme) akis.yaz("Anla", o.uyariSayisi + " uyarı tek olay oldu: " + o.baslik);
        if (!o.guncelleme) akis.yaz("Anla", "Önem: " + o.onem.ad + " (" + o.puan + "/100)");

        // Önceden onaylanmış tek kural: kaba kuvvet denemesi yapan IP 1 saat engellenir.
        if (o.kaynakIp != null && o.basarisizDeneme >= ayarlar.otomatikEngelEsigi())
            mudahale.ipEngelle(o, Duration.ofHours(1), "Otomatik kural", "Kaba kuvvet kuralı");

        if (o.puan >= ayarlar.bildirimEsigi() && !o.bildirildi) {
            o.bildirildi = true;
            olaylar.save(o);
            bildirici.olayiBildir(o.id); // arka planda çalışır
        } else if (!o.guncelleme && !o.bildirildi)
            akis.yaz("Uyar", "Bildirim gönderilmedi: puan eşiğin (" + ayarlar.bildirimEsigi() + ") altında, olay panoda bekliyor");
    }

    // ---------------------------------------------------------------- yardımcılar
    private static Instant zaman(String s) {
        try { return OffsetDateTime.parse(s.replaceFirst("([+-]\\d{2})(\\d{2})$", "$1:$2")).toInstant(); }
        catch (Exception e) { return Instant.now(); }
    }
    private static boolean ozelAg(String ip) {
        return ip.startsWith("10.") || ip.startsWith("192.168.") || ip.startsWith("127.")
                || ip.matches("172\\.(1[6-9]|2\\d|3[01])\\..*");
    }
    private static String ilk(JsonNode... n) {
        for (JsonNode x : n) if (!x.asText("").isBlank() && !x.asText().equals("-")) return x.asText();
        return null;
    }
    private static String kes(String s, int n) { return s.length() <= n ? s : s.substring(0, n); }
}
