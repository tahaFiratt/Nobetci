package com.nobetci.islem;

import com.nobetci.baglanti.WazuhApi;
import com.nobetci.model.*;
import com.nobetci.model.Mudahale.Eylem;
import java.time.*;
import java.util.List;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/** Müdahaleleri uygular ve her birini kimin onayladığıyla birlikte denetim kaydına yazar. */
@Service
public class MudahaleServisi {
    private final Depolar.Olaylar olaylar;
    private final Depolar.ZamanKayitlari zamanlar;
    private final Depolar.Mudahaleler kayitlar;
    private final WazuhApi wazuh;
    private final Akis akis;

    public MudahaleServisi(Depolar.Olaylar olaylar, Depolar.ZamanKayitlari zamanlar,
                           Depolar.Mudahaleler kayitlar, WazuhApi wazuh, Akis akis) {
        this.olaylar = olaylar; this.zamanlar = zamanlar; this.kayitlar = kayitlar; this.wazuh = wazuh; this.akis = akis;
    }

    public synchronized void ipEngelle(Olay o, Duration sure, String kim, String yol) {
        if (o.kaynakIp == null || etkin(Eylem.IP_ENGELLE, o.kaynakIp, o.sunucu)) return;
        // Örnek veride ya da Wazuh bağlı değilken gerçek bir makineye dokunulmaz.
        boolean gercek = !o.ornekVeri && wazuh.mudahaleBagli() && wazuh.ipEngelle(o.ajanNo, o.kaynakIp);
        if (!o.ornekVeri && wazuh.mudahaleBagli() && !gercek)
            throw new IllegalStateException("Wazuh engelleme komutunu kabul etmedi, IP engellenmedi.");
        kaydet(o, Eylem.IP_ENGELLE, o.kaynakIp, sure, kim, yol, !gercek);
        cizelge(o, o.kaynakIp + (sure == null ? " engellendi" : " " + sure.toHours() + " saat engellendi") + " · " + kim);
        akis.yaz("Müdahale", "IP engellendi: " + o.kaynakIp + " · " + kim);
    }

    public synchronized void hesapKilitle(Olay o, String kim, String yol) {
        if (o.kullanici == null || etkin(Eylem.HESAP_KILITLE, o.kullanici, o.sunucu)) return;
        // MVP'de hesap kilitleme simülasyondur; Active Directory bağlantısı sonraki sürümdedir.
        kaydet(o, Eylem.HESAP_KILITLE, o.kullanici, null, kim, yol, true);
        cizelge(o, "Hesap kilitlendi: " + o.kullanici + " · " + kim);
        akis.yaz("Müdahale", "Hesap kilitlendi: " + o.kullanici + " · " + kim);
    }

    /** "Bu giriş benim": alınan önlemler geri alınır, olay yanlış alarm olarak kapanır. */
    public synchronized void girisBenim(Olay o, String kim, String yol) {
        geriAl(o, Eylem.IP_ENGELLE, kim, yol);
        geriAl(o, Eylem.HESAP_KILITLE, kim, yol);
        kapat(o, "Yanlış alarm: giriş onaylandı", kim);
    }

    public synchronized void geriAl(Olay o, Eylem eylem, String kim, String yol) {
        for (Mudahale m : kayitlar.findByOlayIdOrderById(o.id)) {
            if (m.eylem != eylem || !m.etkin) continue;
            if (eylem == Eylem.IP_ENGELLE && !m.simulasyon) wazuh.ipEngeliKaldir(o.ajanNo, m.hedef);
            m.etkin = false;
            kayitlar.save(m);
            boolean ip = eylem == Eylem.IP_ENGELLE;
            Mudahale k = kaydet(o, ip ? Eylem.IP_ENGELI_KALDIR : Eylem.HESAP_AC, m.hedef, null, kim, yol, m.simulasyon);
            k.etkin = false;
            kayitlar.save(k);
            cizelge(o, (ip ? "IP engeli kaldırıldı: " : "Hesap kilidi açıldı: ") + m.hedef + " · " + kim);
            akis.yaz("Müdahale", (ip ? "IP engeli kaldırıldı: " : "Hesap kilidi açıldı: ") + m.hedef);
        }
    }

    public synchronized void kapat(Olay o, String neden, String kim) {
        if (!o.acik) return;
        o.acik = false;
        o.kapanisNedeni = neden;
        olaylar.save(o);
        cizelge(o, "Olay kapatıldı (" + neden + ") · " + kim);
    }

    /** Süresi dolan geçici engelleri kaldırır. */
    @Scheduled(fixedDelay = 30_000)
    public synchronized void suresiDolanlar() {
        for (Mudahale m : kayitlar.findByEtkinTrueAndBitisBefore(Instant.now()))
            olaylar.findById(m.olayId).ifPresent(o -> geriAl(o, m.eylem, "Süre doldu", "Otomatik"));
    }

    private boolean etkin(Eylem e, String hedef, String sunucu) {
        return kayitlar.existsByEylemAndHedefAndSunucuAndEtkinTrue(e, hedef, sunucu);
    }

    private Mudahale kaydet(Olay o, Eylem e, String hedef, Duration sure, String kim, String yol, boolean sim) {
        Mudahale m = new Mudahale();
        m.olayId = o.id; m.eylem = e; m.hedef = hedef; m.sunucu = o.sunucu; m.kararVeren = kim; m.yol = yol;
        m.zaman = Instant.now(); m.bitis = sure == null ? null : m.zaman.plus(sure);
        m.etkin = true; m.simulasyon = sim;
        return kayitlar.save(m);
    }

    /**
     * Otomatik adımlar olayla aynı anda çalışır. Örnek senaryoda olay saati (03.12) gerçek saatten farklı
     * olduğu için bu satırlar senaryo saatiyle yazılır; insan kararları gerçek saatle yazılır.
     */
    void cizelge(Olay o, String metin) {
        boolean otomatik = metin.endsWith("Otomatik kural") || metin.startsWith("Telegram") || metin.startsWith("E-posta");
        zamanlar.save(new ZamanKaydi(o.id, o.ornekVeri && otomatik ? o.sonZaman : Instant.now(), metin));
    }

    public List<Mudahale> hepsi() { return kayitlar.findAllByOrderByIdDesc(); }
}
