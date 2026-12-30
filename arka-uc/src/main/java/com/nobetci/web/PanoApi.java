package com.nobetci.web;

import com.nobetci.Ayarlar;
import com.nobetci.baglanti.*;
import com.nobetci.islem.*;
import com.nobetci.model.*;
import com.nobetci.model.Mudahale.Eylem;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Web panosunun konuştuğu API. */
@RestController
@RequestMapping("/api")
public class PanoApi {
    private final Ayarlar ayarlar;
    private final Depolar.Olaylar olaylar;
    private final Depolar.Uyarilar uyarilar;
    private final Depolar.ZamanKayitlari zamanlar;
    private final MudahaleServisi mudahale;
    private final Bildirici bildirici;
    private final Aciklayici aciklayici;
    private final AnomaliServisi anomali;
    private final TelegramApi telegram;
    private final WazuhApi wazuh;
    private final RaporServisi rapor;
    private final DemoServisi demo;
    private final Akis akis;

    public PanoApi(Ayarlar ayarlar, Depolar.Olaylar olaylar, Depolar.Uyarilar uyarilar, Depolar.ZamanKayitlari zamanlar,
                   MudahaleServisi mudahale, Bildirici bildirici, Aciklayici aciklayici, AnomaliServisi anomali,
                   TelegramApi telegram, WazuhApi wazuh, RaporServisi rapor, DemoServisi demo, Akis akis) {
        this.ayarlar = ayarlar; this.olaylar = olaylar; this.uyarilar = uyarilar; this.zamanlar = zamanlar;
        this.mudahale = mudahale; this.bildirici = bildirici; this.aciklayici = aciklayici; this.anomali = anomali;
        this.telegram = telegram; this.wazuh = wazuh; this.rapor = rapor; this.demo = demo; this.akis = akis;
    }

    @GetMapping("/pano")
    public Map<String, Object> pano() {
        return Map.of("ozet", rapor.ozet(), "olaylar", olaylar.findAllByOrderByAcikDescPuanDescSonZamanDesc(), "akis", akis.hepsi());
    }

    @GetMapping("/olaylar/{id}")
    public Map<String, Object> olay(@PathVariable Long id) {
        Olay o = bul(id);
        return Map.of("olay", o, "zaman", zamanlar.findByOlayIdOrderByZamanAscIdAsc(id),
                "uyarilar", uyarilar.findByOlayIdOrderByZaman(id),
                "mudahaleler", mudahale.hepsi().stream().filter(m -> id.equals(m.olayId)).toList(),
                "mesaj", bildirici.mesaj(o), "dugmeler", bildirici.dugmeler(o));
    }

    @PostMapping("/olaylar/{id}/{eylem}")
    public void uygula(@PathVariable Long id, @PathVariable String eylem) {
        Olay o = bul(id);
        String kim = "Murat", yol = "Web panosu";
        if (!o.acik) throw new ResponseStatusException(HttpStatus.CONFLICT, "Olay kapalı");
        try {
            switch (eylem) {
                case "engelle" -> mudahale.ipEngelle(o, null, kim, yol);
                case "kilitle" -> mudahale.hesapKilitle(o, kim, yol);
                case "benim" -> mudahale.girisBenim(o, kim, yol);
                case "engeli-kaldir" -> mudahale.geriAl(o, Eylem.IP_ENGELLE, kim, yol);
                case "kilidi-ac" -> mudahale.geriAl(o, Eylem.HESAP_KILITLE, kim, yol);
                case "kapat" -> mudahale.kapat(o, "Çözüldü", kim);
                default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, e.getMessage());
        }
    }

    @GetMapping("/mudahaleler")
    public List<Mudahale> mudahaleler() { return mudahale.hepsi(); }

    @GetMapping("/rapor")
    public RaporServisi.Rapor rapor() { return rapor.hazirla(); }

    @GetMapping(value = "/rapor.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> pdf() {
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=nobetci-haftalik-rapor.pdf").body(rapor.pdf());
    }

    @GetMapping("/baglantilar")
    public List<Map<String, Object>> baglantilar() {
        return List.of(
                bag("Wazuh uyarıları", wazuh.okumaBagli(), "Uyarılar 10 saniyede bir çekiliyor", "Kayıtlar demo senaryolarından geliyor"),
                bag("Wazuh müdahalesi", wazuh.mudahaleBagli(), "Onaylanan IP ajanda engelleniyor", "IP engelleme simülasyon olarak çalışıyor"),
                bag("Anomali modeli", anomali.hazir(), "Isolation Forest çalışıyor", "Modele ulaşılamıyor, yalnızca kurallar kullanılıyor"),
                bag("Dil modeli", aciklayici.modelBagli(), ayarlar.llm().model() + " · kişisel bilgiler maskeleniyor", "Hazır Türkçe açıklamalar kullanılıyor"),
                bag("Telegram", telegram.bagli(), "Uyarılar telefona gidiyor", "Mesaj yalnızca panoda gösteriliyor"),
                bag("E-posta uyarısı", bildirici.epostaBagli(ayarlar.eposta().murat()), "Murat'a gönderiliyor", "SMTP bilgisi girilmedi"),
                bag("Haftalık rapor e-postası", bildirici.epostaBagli(ayarlar.eposta().ayten()), "Her pazartesi 09.00", "Rapor panodan indirilebilir"));
    }
    private static Map<String, Object> bag(String ad, boolean acik, String acikMetin, String kapaliMetin) {
        return Map.of("ad", ad, "bagli", acik, "aciklama", acik ? acikMetin : kapaliMetin);
    }

    @PostMapping("/demo/sifirla")
    public void sifirla() {
        if (wazuh.okumaBagli()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Wazuh bağlıyken kayıtlar silinemez");
        demo.sifirla();
    }

    @PostMapping("/demo/{senaryo}")
    public void senaryo(@PathVariable String senaryo) {
        try { demo.baslat(senaryo); }
        catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.NOT_FOUND); }
    }

    private Olay bul(Long id) { return olaylar.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)); }
}
