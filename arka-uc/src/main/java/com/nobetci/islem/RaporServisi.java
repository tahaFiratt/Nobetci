package com.nobetci.islem;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import com.nobetci.Ayarlar;
import com.nobetci.model.*;
import java.awt.Color;
import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.*;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/** Yöneticiye giden bir sayfalık haftalık rapor. */
@Service
public class RaporServisi {
    public record Ozet(long acikKritik, long engellenenIp, int guncellemeEksik) {}
    public record Satir(Instant zaman, String baslik, String onem, String sonuc) {}
    public record Rapor(String firma, String donem, String sonuc, long incelenenKayit, int olay, long kritik,
                        long engellenenIp, List<Satir> olaylar, List<String> acikRiskler, String karar, boolean ornekVeri) {}

    private static final DateTimeFormatter GUN = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("tr"));
    private static final DateTimeFormatter AN = DateTimeFormatter.ofPattern("d MMM HH.mm", Locale.forLanguageTag("tr")).withZone(Aciklayici.BOLGE);

    private final Ayarlar ayarlar;
    private final Depolar.Olaylar olaylar;
    private final Depolar.Uyarilar uyarilar;
    private final Depolar.Mudahaleler mudahaleler;
    private final Bildirici bildirici;

    public RaporServisi(Ayarlar ayarlar, Depolar.Olaylar olaylar, Depolar.Uyarilar uyarilar,
                        Depolar.Mudahaleler mudahaleler, Bildirici bildirici) {
        this.ayarlar = ayarlar; this.olaylar = olaylar; this.uyarilar = uyarilar;
        this.mudahaleler = mudahaleler; this.bildirici = bildirici;
    }

    private static Instant haftaBasi() { return Instant.now().minus(Duration.ofDays(7)); }

    public Ozet ozet() {
        List<Olay> h = olaylar.findAll();
        return new Ozet(h.stream().filter(o -> o.acik && o.onem == Onem.KRITIK).count(), engellenen(),
                h.stream().filter(o -> o.acik && o.guncelleme).mapToInt(o -> o.uyariSayisi).sum());
    }

    private long engellenen() {
        return mudahaleler.findByZamanAfter(haftaBasi()).stream()
                .filter(m -> m.eylem == Mudahale.Eylem.IP_ENGELLE).map(m -> m.hedef).distinct().count();
    }

    public Rapor hazirla() {
        List<Olay> hafta = olaylar.findBySonZamanAfterOrderByPuanDesc(haftaBasi());
        List<Olay> saldiri = hafta.stream().filter(o -> !o.guncelleme).toList();
        long kritik = saldiri.stream().filter(o -> o.onem == Onem.KRITIK).count();
        long bekleyen = saldiri.stream().filter(o -> o.acik && o.puan >= ayarlar.bildirimEsigi()).count();
        List<String> risk = new ArrayList<>();
        for (Olay o : olaylar.findByAcikTrueAndGuncellemeTrue()) risk.add(o.baslik + ".");
        if (bekleyen > 0) risk.add(bekleyen + " önemli olay henüz kapatılmadı.");
        String sonuc = saldiri.isEmpty() ? "Bu hafta güvenlik olayı yaşanmadı."
                : "Bu hafta " + saldiri.size() + " olay yaşandı" + (kritik > 0 ? ", " + kritik + " tanesi kritik" : "")
                + ". " + (bekleyen == 0 ? "Önemli olayların hepsi sonuçlandırıldı." : bekleyen + " olay bilgi işlem sorumlusunun kararını bekliyor.");
        LocalDate b = LocalDate.now(Aciklayici.BOLGE);
        return new Rapor(ayarlar.firma(), GUN.format(b.minusDays(7)) + " - " + GUN.format(b), sonuc,
                uyarilar.findByZamanAfter(haftaBasi()).stream().mapToLong(u -> u.adet).sum(), saldiri.size(), kritik, engellenen(),
                saldiri.stream().limit(8).map(o -> new Satir(o.sonZaman, o.baslik, o.onem.ad, sonuc(o))).toList(),
                risk, risk.isEmpty() ? "Sizden beklenen bir karar yok."
                        : "Bilgi işlem sorumlusundan açık risklerin ne zaman kapanacağını sorun.",
                hafta.stream().anyMatch(o -> o.ornekVeri));
    }

    private String sonuc(Olay o) {
        List<String> s = new ArrayList<>();
        for (Mudahale m : mudahaleler.findByOlayIdOrderById(o.id)) {
            if (m.eylem == Mudahale.Eylem.IP_ENGELLE) s.add("IP engellendi");
            if (m.eylem == Mudahale.Eylem.HESAP_KILITLE) s.add("hesap kilitlendi");
        }
        s.add(o.acik ? "açık" : o.kapanisNedeni.toLowerCase(Locale.forLanguageTag("tr")));
        return String.join(", ", new LinkedHashSet<>(s));
    }

    public byte[] pdf() {
        Rapor r = hazirla();
        try {
            BaseFont duz = yazi("DejaVuSans.ttf"), kalin = yazi("DejaVuSans-Bold.ttf");
            Color koyu = new Color(22, 32, 43), gri = new Color(90, 102, 115);
            Font b = new Font(kalin, 20, 0, koyu), a = new Font(kalin, 12, 0, koyu), m = new Font(duz, 10.5f, 0, koyu), k = new Font(duz, 9, 0, gri);
            ByteArrayOutputStream cikti = new ByteArrayOutputStream();
            Document d = new Document(PageSize.A4, 54, 54, 50, 44);
            PdfWriter.getInstance(d, cikti);
            d.open();
            d.add(new Paragraph("Haftalık güvenlik raporu", b));
            d.add(new Paragraph(r.firma() + " · " + r.donem() + (r.ornekVeri() ? " · Örnek veri içerir" : ""), k));
            Paragraph s = new Paragraph(r.sonuc(), new Font(duz, 13, 0, koyu));
            s.setLeading(19); s.setSpacingBefore(16); s.setSpacingAfter(14);
            d.add(s);

            PdfPTable t = new PdfPTable(4);
            t.setWidthPercentage(100);
            String[][] kutu = {{"" + r.incelenenKayit(), "incelenen kayıt"}, {"" + r.olay(), "olay"},
                    {"" + r.kritik(), "kritik olay"}, {"" + r.engellenenIp(), "engellenen IP"}};
            for (String[] x : kutu) {
                PdfPCell h = new PdfPCell();
                h.addElement(new Paragraph(x[0], new Font(kalin, 17, 0, koyu)));
                h.addElement(new Paragraph(x[1], k));
                h.setPadding(9); h.setBorderColor(new Color(205, 212, 219));
                t.addCell(h);
            }
            d.add(t);

            baslik(d, "Bu haftanın olayları", a);
            if (r.olaylar().isEmpty()) d.add(new Paragraph("Kayıtlı olay yok.", m));
            else {
                PdfPTable o = new PdfPTable(new float[]{1.5f, 4.2f, 1.2f, 3.4f});
                o.setWidthPercentage(100);
                for (String x : List.of("Zaman", "Olay", "Önem", "Sonuç")) hucre(o, x, new Font(kalin, 9, 0, gri));
                for (Satir x : r.olaylar()) {
                    hucre(o, AN.format(x.zaman()), k); hucre(o, x.baslik(), new Font(duz, 9.5f, 0, koyu));
                    hucre(o, x.onem(), new Font(duz, 9.5f, 0, koyu)); hucre(o, x.sonuc(), new Font(duz, 9.5f, 0, koyu));
                }
                d.add(o);
            }
            baslik(d, "Açık riskler", a);
            if (r.acikRiskler().isEmpty()) d.add(new Paragraph("Açık risk yok.", m));
            for (String x : r.acikRiskler()) d.add(new Paragraph("•  " + x, m));
            baslik(d, "Sizden beklenen", a);
            d.add(new Paragraph(r.karar(), m));
            Paragraph son = new Paragraph("Nöbetçi tarafından " + GUN.format(LocalDate.now(Aciklayici.BOLGE)) + " tarihinde oluşturuldu.", k);
            son.setSpacingBefore(26);
            d.add(son);
            d.close();
            return cikti.toByteArray();
        } catch (Exception e) { throw new IllegalStateException("Rapor oluşturulamadı", e); }
    }

    private static void baslik(Document d, String s, Font f) throws Exception {
        Paragraph p = new Paragraph(s, f);
        p.setSpacingBefore(20); p.setSpacingAfter(7);
        d.add(p);
    }
    private static void hucre(PdfPTable t, String s, Font f) {
        PdfPCell h = new PdfPCell(new Phrase(s, f));
        h.setBorder(Rectangle.BOTTOM); h.setBorderColor(new Color(220, 225, 230)); h.setPadding(6); h.setPaddingLeft(0);
        t.addCell(h);
    }
    private static BaseFont yazi(String ad) throws Exception {
        try (InputStream g = RaporServisi.class.getResourceAsStream("/fonts/" + ad)) {
            return BaseFont.createFont(ad, BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, g.readAllBytes(), null);
        }
    }

    /** Her pazartesi 09.00'da yöneticiye e-postayla gider. */
    @Scheduled(cron = "0 0 9 * * MON", zone = "Europe/Istanbul")
    public void pazartesiGonder() {
        if (!bildirici.epostaBagli(ayarlar.eposta().ayten())) return;
        try { bildirici.epostaGonder(ayarlar.eposta().ayten(), "Nöbetçi · Haftalık güvenlik raporu", hazirla().sonuc() + "\n\nBir sayfalık rapor ektedir.", pdf()); }
        catch (Exception e) { LoggerFactory.getLogger(getClass()).warn("Haftalık rapor gönderilemedi: {}", e.getMessage()); }
    }
}
