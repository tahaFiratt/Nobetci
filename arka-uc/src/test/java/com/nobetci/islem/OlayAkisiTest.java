package com.nobetci.islem;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowagie.text.pdf.PdfReader;
import com.nobetci.KkRapor;
import com.nobetci.baglanti.AnomaliServisi;
import com.nobetci.baglanti.TelegramApi;
import com.nobetci.model.*;
import com.nobetci.model.Mudahale.Eylem;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * SPEC.md'deki kabul kriterlerini gerçek Spring uygulaması ve gerçek bir veritabanı (H2) ile dener.
 * Yalnızca dışarıdaki iki servis taklittir: Telegram ve anomali modeli.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:akis;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.main.banner-mode=off", "logging.level.root=ERROR"})
@ExtendWith(KkRapor.class)
class OlayAkisiTest {
    @Autowired DemoServisi demo;
    @Autowired OlayServisi servis;
    @Autowired MudahaleServisi mudahale;
    @Autowired Depolar.Olaylar olaylar;
    @Autowired Depolar.Mudahaleler mudahaleler;
    @Autowired TelegramDinleyici telefon;
    @Autowired RaporServisi rapor;
    @Autowired ObjectMapper json;
    @MockitoBean TelegramApi telegram;
    @MockitoBean AnomaliServisi model;

    @BeforeEach
    void hazirla() {
        when(telegram.bagli()).thenReturn(true);
        when(telegram.sohbet()).thenReturn("77");
        modelPuani(94, true);
        demo.sifirla();
    }

    /** Bildirim arka planda gider; geciken bir mesaj sonraki testin sayımına karışmasın. */
    @AfterEach
    void bekle() throws InterruptedException { Thread.sleep(300); }

    private void modelPuani(int puan, boolean anomali) {
        when(model.puanla(any(), any(), anyDouble(), anyInt(), anyBoolean(), anyInt(), anyBoolean()))
                .thenReturn(new AnomaliServisi.Sonuc(puan, anomali, anomali ? List.of("Alışılmadık saat") : List.of()));
    }

    /** Güncelleme bulgusu dışındaki tek olay. */
    private Olay olay() {
        List<Olay> l = olaylar.findAll().stream().filter(o -> !o.guncelleme).toList();
        assertEquals(1, l.size(), "beklenen olay sayısı 1");
        return l.get(0);
    }

    private void telefondanBas(String eylem, Long olayNo, String sohbet) throws Exception {
        telefon.isle(json.readTree("""
                {"callback_query":{"id":"q1","data":"%s:%d","message":{"message_id":5,"chat":{"id":%s}}}}"""
                .formatted(eylem, olayNo, sohbet)));
    }

    @Test @DisplayName("KK-1 Normal giriş olay açmaz, bildirim göndermez")
    void normalGiris() {
        modelPuani(21, false);
        demo.baslat("normal-giris");
        assertTrue(olaylar.findAll().stream().allMatch(o -> o.guncelleme));
        verify(telegram, after(500).never()).gonder(any(), any(), any());
    }

    @Test @DisplayName("KK-2 İlişkili üç uyarı tek olay olur ve telefona tek mesaj gider")
    void tekOlayTekMesaj() {
        demo.baslat("gece-girisi");
        Olay o = olay();
        assertEquals(3, o.uyariSayisi);
        assertEquals(Onem.KRITIK, o.onem);
        verify(telegram, after(1500).times(1)).gonder(eq("77"), contains("KRİTİK"), any());
    }

    @Test @DisplayName("KK-3 Kaba kuvvet denemesinde IP onay beklemeden 1 saat engellenir")
    void otomatikEngel() {
        demo.baslat("parola-denemesi");
        Mudahale m = mudahaleler.findByOlayIdOrderById(olay().id).get(0);
        assertEquals(Eylem.IP_ENGELLE, m.eylem);
        assertEquals("Otomatik kural", m.kararVeren);
        assertEquals(Duration.ofHours(1), Duration.between(m.zaman, m.bitis));
    }

    @Test @DisplayName("KK-4 Hesap yalnızca onayla kilitlenir; kim ve nereden onayladığı kaydedilir")
    void telefondanKilitle() throws Exception {
        demo.baslat("gece-girisi");
        Olay o = olay();
        assertFalse(mudahaleler.existsByEylemAndHedefAndSunucuAndEtkinTrue(Eylem.HESAP_KILITLE, o.kullanici, o.sunucu));
        telefondanBas("kilitle", o.id, "77");
        Mudahale m = mudahaleler.findAllByOrderByIdDesc().get(0);
        assertEquals(Eylem.HESAP_KILITLE, m.eylem);
        assertEquals("Murat", m.kararVeren);
        assertEquals("Telegram", m.yol);
    }

    @Test @DisplayName("KK-5 Kapanmış olaya telefondan müdahale edilemez")
    void kapaliOlay() throws Exception {
        demo.baslat("supheli-giris");
        Olay o = olay();
        telefondanBas("benim", o.id, "77");
        telefondanBas("engelle", o.id, "77");
        verify(telegram).dokunusuYanitla("q1", "Bu olay artık açık değil.");
        assertTrue(mudahaleler.findByOlayIdOrderById(o.id).isEmpty());
    }

    @Test @DisplayName("KK-6 Yetkisiz Telegram sohbetinden gelen onay reddedilir")
    void yabanciSohbet() throws Exception {
        demo.baslat("gece-girisi");
        Olay o = olay();
        telefondanBas("kilitle", o.id, "99");
        verify(telegram).dokunusuYanitla("q1", "Bu işlem için yetkiniz yok.");
        assertFalse(mudahaleler.existsByEylemAndHedefAndSunucuAndEtkinTrue(Eylem.HESAP_KILITLE, o.kullanici, o.sunucu));
    }

    @Test @DisplayName("KK-7 Kuralların yakalayamadığı girişi model yakalar; IP engeli onay bekler")
    void modelYakalar() {
        demo.baslat("supheli-giris");
        Olay o = olay();
        assertEquals(0, o.basarisizDeneme);
        assertEquals(Onem.YUKSEK, o.onem);
        assertTrue(mudahaleler.findByOlayIdOrderById(o.id).isEmpty());
    }

    @Test @DisplayName("KK-8 Puanı 60'ın altındaki olay için telefona mesaj gitmez")
    void esikAlti() {
        demo.baslat("parola-denemesi");
        assertTrue(olay().puan < 60);
        verify(telegram, after(500).never()).gonder(any(), any(), any());
    }

    @Test @DisplayName("KK-9 Dil modeline giden metinde kullanıcı adı, sunucu ve IP bulunmaz")
    void maskeli() {
        demo.baslat("gece-girisi");
        String m = olay().maskeliMetin;
        assertFalse(m.contains("muhasebe") || m.contains("Muhasebe") || m.contains("203.0.113.45"), m);
        assertTrue(m.contains("KULLANICI_1") && m.contains("IP_1"));
    }

    @Test @DisplayName("KK-10 Haftalık rapor tek sayfalık PDF olarak üretilir")
    void tekSayfaRapor() throws Exception {
        demo.baslat("gece-girisi");
        assertEquals(1, new PdfReader(rapor.pdf()).getNumberOfPages());
    }

    @Test @DisplayName("KK-12 Anomali modeli çalışmazsa saldırı yine olay olur")
    void modelKapali() {
        when(model.puanla(any(), any(), anyDouble(), anyInt(), anyBoolean(), anyInt(), anyBoolean())).thenReturn(null);
        demo.baslat("gece-girisi");
        assertEquals(Onem.KRITIK, olay().onem);
    }

    /** 20 yanlış denemelik bir uyarı; yalnızca saati değişir. */
    private void denemeUyarisi(String no, String saat) throws Exception {
        servis.isle(List.of(json.readTree("""
                {"id":"%s","timestamp":"2026-12-30T%s:00.000+0300","agent":{"id":"009","name":"Test sunucusu"},
                 "rule":{"id":"5712","level":10,"description":"Yanlış parola","groups":["authentication_failures"],"firedtimes":20},
                 "data":{"srcip":"198.51.100.9","dstuser":"ali"}}""".formatted(no, saat))), true);
    }

    @Test @DisplayName("KK-2 Sınır: 30. dakikadaki uyarı aynı olaya, 31. dakikadaki yeni olaya gider")
    void birlestirmeSiniri() throws Exception {
        denemeUyarisi("sinir-1", "02:00");
        denemeUyarisi("sinir-2", "02:30");
        assertEquals(2, olay().uyariSayisi);
        denemeUyarisi("sinir-3", "03:01");
        assertEquals(2, olaylar.findAll().stream().filter(o -> !o.guncelleme).count());
    }

    @Test @DisplayName("KK-13 Yanlışlıkla kilitlenen hesap geri açılır; kimin açtığı kaydedilir")
    void kilidiAc() {
        demo.baslat("gece-girisi");
        Olay o = olay();
        mudahale.hesapKilitle(o, "Murat", "Web panosu");
        mudahale.geriAl(o, Eylem.HESAP_KILITLE, "Murat", "Web panosu");
        assertFalse(mudahaleler.existsByEylemAndHedefAndSunucuAndEtkinTrue(Eylem.HESAP_KILITLE, o.kullanici, o.sunucu));
        Mudahale m = mudahaleler.findAllByOrderByIdDesc().get(0);
        assertEquals(Eylem.HESAP_AC, m.eylem);
        assertEquals("Murat", m.kararVeren);
    }
}
