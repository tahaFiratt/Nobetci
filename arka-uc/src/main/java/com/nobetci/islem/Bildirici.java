package com.nobetci.islem;

import com.nobetci.Ayarlar;
import com.nobetci.baglanti.TelegramApi;
import com.nobetci.model.*;
import java.util.*;
import org.slf4j.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/** Önemli olayı Telegram ve e-postayla iletir. Önce dil modelinden açıklama ister. */
@Service
public class Bildirici {
    private static final Logger log = LoggerFactory.getLogger(Bildirici.class);
    private final Ayarlar ayarlar;
    private final Depolar.Olaylar olaylar;
    private final Depolar.Mudahaleler mudahaleler;
    private final Aciklayici aciklayici;
    private final MudahaleServisi mudahale;
    private final TelegramApi telegram;
    private final ObjectProvider<JavaMailSender> posta;
    private final Akis akis;

    public Bildirici(Ayarlar ayarlar, Depolar.Olaylar olaylar, Depolar.Mudahaleler mudahaleler, Aciklayici aciklayici,
                     MudahaleServisi mudahale, TelegramApi telegram, ObjectProvider<JavaMailSender> posta, Akis akis) {
        this.ayarlar = ayarlar; this.olaylar = olaylar; this.mudahaleler = mudahaleler; this.aciklayici = aciklayici;
        this.mudahale = mudahale; this.telegram = telegram; this.posta = posta; this.akis = akis;
    }

    public boolean epostaBagli(String alici) {
        return posta.getIfAvailable() instanceof JavaMailSenderImpl m && Ayarlar.dolu(m.getHost()) && Ayarlar.dolu(alici);
    }

    @Async
    public void olayiBildir(Long olayId) {
        Olay o = olaylar.findById(olayId).orElse(null);
        if (o == null) return;
        if (aciklayici.modeleSor(o)) {
            // Model cevap verirken kullanıcı olayı kapatmış olabilir; yalnızca açıklama alanları güncellenir.
            Olay g = olaylar.findById(olayId).orElse(null);
            if (g == null) return;
            g.neOldu = o.neOldu; g.neKadarCiddi = o.neKadarCiddi; g.neYapmali = o.neYapmali;
            g.aciklamaKaynagi = o.aciklamaKaynagi; g.maskeliMetin = o.maskeliMetin;
            o = olaylar.save(g);
            akis.yaz("Anla", "Dil modeli olayı Türkçe açıkladı (kişisel bilgiler maskelendi)");
        }
        String metin = mesaj(o);
        if (telegram.bagli()) {
            try {
                telegram.gonder(telegram.sohbet(), metin, dugmeler(o));
                mudahale.cizelge(o, "Telegram uyarısı gönderildi");
                akis.yaz("Uyar", "Telegram mesajı telefona gönderildi");
            } catch (Exception e) {
                log.warn("Telegram mesajı gönderilemedi: {}", e.getMessage());
                akis.yaz("Uyar", "Telegram mesajı gönderilemedi, olay panoda");
            }
        } else akis.yaz("Uyar", "Telegram bağlı değil, mesaj yalnızca panoda gösteriliyor");
        if (epostaBagli(ayarlar.eposta().murat())) {
            try {
                epostaGonder(ayarlar.eposta().murat(), "Nöbetçi · " + o.onem.ad + ": " + o.baslik, metin, null);
                mudahale.cizelge(o, "E-posta uyarısı gönderildi");
                akis.yaz("Uyar", "E-posta uyarısı gönderildi");
            } catch (Exception e) {
                log.warn("E-posta gönderilemedi: {}", e.getMessage());
                akis.yaz("Uyar", "E-posta gönderilemedi");
            }
        }
    }

    /** Dokümandaki Şekil 3.3 düzeni: ne oldu, ne yapıldı, ne öneriliyor. */
    public String mesaj(Olay o) {
        String yapilan = mudahaleler.findByOlayIdOrderById(o.id).stream()
                .filter(m -> m.eylem == Mudahale.Eylem.IP_ENGELLE && m.etkin).findFirst()
                .map(m -> "Saldırgan IP " + (m.bitis == null ? "" : "1 saat ") + "engellendi.")
                .orElse(ipEngelli(o) ? "Bu IP zaten engelliydi." : "Henüz bir işlem yapılmadı, kararınız bekleniyor.");
        return o.onem.ad.toUpperCase(Locale.forLanguageTag("tr")) + " · " + o.sunucu + "\n\n" + o.neOldu
                + "\n\nYapılan:\n" + yapilan + "\n\nÖnerilen:\n" + o.neYapmali
                + (o.ornekVeri ? "\n\n(Örnek veri)" : "");
    }

    private boolean ipEngelli(Olay o) {
        return o.kaynakIp != null && mudahaleler
                .existsByEylemAndHedefAndSunucuAndEtkinTrue(Mudahale.Eylem.IP_ENGELLE, o.kaynakIp, o.sunucu);
    }

    public List<Map<String, String>> dugmeler(Olay o) {
        List<Map<String, String>> d = new ArrayList<>();
        if (o.kaynakIp != null && !ipEngelli(o)) d.add(Map.of("text", "IP'yi engelle", "callback_data", "engelle:" + o.id));
        if (o.girisBasarili) {
            d.add(Map.of("text", "Hesabı kilitle", "callback_data", "kilitle:" + o.id));
            d.add(Map.of("text", "Bu giriş benim", "callback_data", "benim:" + o.id));
        }
        return d;
    }

    public void epostaGonder(String kime, String konu, String metin, byte[] pdf) throws Exception {
        JavaMailSender g = posta.getObject();
        var m = g.createMimeMessage();
        var y = new MimeMessageHelper(m, pdf != null, "UTF-8");
        y.setFrom(ayarlar.eposta().gonderen()); y.setTo(kime); y.setSubject(konu); y.setText(metin);
        if (pdf != null) y.addAttachment("nobetci-haftalik-rapor.pdf", new org.springframework.core.io.ByteArrayResource(pdf));
        g.send(m);
    }
}
