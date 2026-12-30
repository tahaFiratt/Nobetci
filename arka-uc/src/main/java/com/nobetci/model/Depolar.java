package com.nobetci.model;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;

/** Veritabanı erişimi. Sorguları Spring Data, metot adından kendisi üretir. */
public interface Depolar {
    interface Uyarilar extends JpaRepository<Uyari, Long> {
        boolean existsByDisKimlik(String disKimlik);
        List<Uyari> findByOlayIdOrderByZaman(Long olayId);
        List<Uyari> findByZamanAfter(Instant sinir);
        boolean existsByKullaniciAndKaynakIpAndTur(String kullanici, String ip, Tur tur);
    }
    interface Olaylar extends JpaRepository<Olay, Long> {
        List<Olay> findAllByOrderByAcikDescPuanDescSonZamanDesc();
        List<Olay> findByAcikTrueAndSunucu(String sunucu);
        List<Olay> findByAcikTrueAndGuncellemeTrue();
        List<Olay> findBySonZamanAfterOrderByPuanDesc(Instant sinir);
    }
    interface ZamanKayitlari extends JpaRepository<ZamanKaydi, Long> {
        List<ZamanKaydi> findByOlayIdOrderByZamanAscIdAsc(Long olayId);
    }
    interface Mudahaleler extends JpaRepository<Mudahale, Long> {
        List<Mudahale> findAllByOrderByIdDesc();
        List<Mudahale> findByOlayIdOrderById(Long olayId);
        List<Mudahale> findByEtkinTrueAndBitisBefore(Instant an);
        List<Mudahale> findByZamanAfter(Instant sinir);
        boolean existsByEylemAndHedefAndSunucuAndEtkinTrue(Mudahale.Eylem e, String hedef, String sunucu);
    }
}
