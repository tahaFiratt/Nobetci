package com.nobetci.islem;

import com.fasterxml.jackson.databind.*;
import com.nobetci.model.Depolar;
import com.nobetci.model.Olay;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/**
 * Demo senaryoları. Hiçbir makineye saldırmaz: Wazuh'un ürettiği biçimde örnek uyarılar yazar ve bunları
 * gerçek uyarılarla aynı yoldan (OlayServisi.isle) geçirir. IP'ler belgelerde kullanılmak üzere ayrılmış adreslerdir.
 */
@Service
public class DemoServisi {
    private static final DateTimeFormatter WAZUH = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSZ");
    private final ObjectMapper json;
    private final OlayServisi servis;
    private final Depolar.Uyarilar uyarilar;
    private final Depolar.Olaylar olaylar;
    private final Depolar.ZamanKayitlari zamanlar;
    private final Depolar.Mudahaleler mudahaleler;
    private final Akis akis;

    public DemoServisi(ObjectMapper json, OlayServisi servis, Depolar.Uyarilar uyarilar, Depolar.Olaylar olaylar,
                       Depolar.ZamanKayitlari zamanlar, Depolar.Mudahaleler mudahaleler, Akis akis) {
        this.json = json; this.servis = servis; this.uyarilar = uyarilar; this.olaylar = olaylar;
        this.zamanlar = zamanlar; this.mudahaleler = mudahaleler; this.akis = akis;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void ilkKurulum() { if (olaylar.count() == 0) guncellemeBulgulari(); }

    /** Demo kayıtlarını siler, başlangıç durumuna döner. */
    public void sifirla() {
        synchronized (servis) {
            uyarilar.deleteAll(); zamanlar.deleteAll(); mudahaleler.deleteAll(); olaylar.deleteAll();
            akis.temizle();
        }
        guncellemeBulgulari();
        akis.temizle();
    }

    private void guncellemeBulgulari() {
        ZonedDateTime z = ZonedDateTime.now(Aciklayici.BOLGE).minusHours(5);
        servis.isle(List.of(
                uyari(z, "011", "Depo bilgisayarı", 7, "23504", "Eksik Windows güvenlik güncellemesi", "vulnerability-detector", 1, null, null, null),
                uyari(z, "014", "Muhasebe bilgisayarı", 7, "23504", "Eksik Windows güvenlik güncellemesi", "vulnerability-detector", 1, null, null, null)), true);
    }

    public void baslat(String senaryo) {
        akis.temizle();
        switch (senaryo) {
            case "gece-girisi" -> {
                oncekiniSil("Muhasebe sunucusu");
                ZonedDateTime z = saat(3, 12);
                servis.isle(List.of(
                        uyari(z.plusSeconds(4), "003", "Muhasebe sunucusu", 10, "60204", "Çok sayıda başarısız uzak masaüstü girişi", "authentication_failures", 412, "muhasebe", "203.0.113.45", "Hollanda"),
                        uyari(z.plusSeconds(31), "003", "Muhasebe sunucusu", 3, "60106", "Uzak masaüstü girişi başarılı", "authentication_success", 1, "muhasebe", "203.0.113.45", "Hollanda"),
                        uyari(z.plusSeconds(47), "003", "Muhasebe sunucusu", 8, "60109", "Yeni yerel yönetici hesabı", "adduser", 1, "destek_01", null, null)), true);
            }
            case "parola-denemesi" -> {
                oncekiniSil("Web sunucusu");
                servis.isle(List.of(uyari(saat(4, 40), "005", "Web sunucusu", 10, "5712", "SSH: çok sayıda başarısız giriş", "authentication_failures", 240, "root", "198.51.100.23", "Brezilya")), true);
            }
            case "supheli-giris" -> {
                oncekiniSil("Dosya sunucusu");
                servis.isle(List.of(uyari(saat(23, 40), "004", "Dosya sunucusu", 3, "60106", "Uzak masaüstü girişi başarılı", "authentication_success", 1, "ayse.satis", "192.0.2.77", "Almanya")), true);
            }
            case "normal-giris" -> {
                ZonedDateTime z = saat(9, 24);
                while (z.getDayOfWeek().getValue() > 5) z = z.minusDays(1);
                servis.isle(List.of(uyari(z, "003", "Muhasebe sunucusu", 3, "60106",
                        "Uzak masaüstü girişi başarılı", "authentication_success", 1, "muhasebe", "192.168.1.34", null)), true);
            }
            default -> throw new IllegalArgumentException("Bilinmeyen senaryo");
        }
    }

    /** Aynı senaryo ikinci kez başlatılınca eski örnek olay silinir; gerçek olaylara dokunulmaz. */
    private void oncekiniSil(String sunucu) {
        synchronized (servis) {
            for (Olay o : olaylar.findAll()) {
                if (!o.ornekVeri || o.guncelleme || !sunucu.equals(o.sunucu)) continue;
                uyarilar.deleteAll(uyarilar.findByOlayIdOrderByZaman(o.id));
                zamanlar.deleteAll(zamanlar.findByOlayIdOrderByZamanAscIdAsc(o.id));
                mudahaleler.deleteAll(mudahaleler.findByOlayIdOrderById(o.id));
                olaylar.delete(o);
            }
        }
    }

    /** Verilen saatin geçmişte kalan en yakın hâli (bugün ya da dün). */
    private static ZonedDateTime saat(int s, int d) {
        ZonedDateTime simdi = ZonedDateTime.now(Aciklayici.BOLGE);
        ZonedDateTime z = simdi.with(LocalTime.of(s, d));
        return z.plusMinutes(1).isAfter(simdi) ? z.minusDays(1) : z;
    }

    private JsonNode uyari(ZonedDateTime z, String ajan, String sunucu, int seviye, String kural, String aciklama,
                           String grup, int adet, String kullanici, String ip, String ulke) {
        Map<String, Object> veri = new LinkedHashMap<>();
        if (ip != null) veri.put("srcip", ip);
        if (kullanici != null) veri.put("dstuser", kullanici);
        Map<String, Object> u = new LinkedHashMap<>();
        u.put("timestamp", WAZUH.format(z));
        u.put("id", "demo-" + UUID.randomUUID());
        u.put("agent", Map.of("id", ajan, "name", sunucu));
        u.put("rule", new TreeMap<>(Map.of("id", kural, "level", seviye, "description", aciklama, "groups", List.of(grup), "firedtimes", adet)));
        u.put("data", veri);
        if (ulke != null) u.put("GeoLocation", Map.of("country_name", ulke));
        return json.valueToTree(u);
    }
}
