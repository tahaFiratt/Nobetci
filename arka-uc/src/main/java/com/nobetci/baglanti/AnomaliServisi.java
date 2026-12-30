package com.nobetci.baglanti;

import com.nobetci.Ayarlar;
import java.util.List;
import java.util.Map;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/** Python'daki Isolation Forest servisine soru sorar. */
@Service
public class AnomaliServisi {
    public record Sonuc(int puan, boolean anomali, List<String> gerekceler) {}

    private final RestClient http;

    public AnomaliServisi(Ayarlar a) { http = Http.istemci(a.mlUrl(), 5); }

    /** Servis kapalıysa null döner; olay o zaman yalnızca kurallarla puanlanır. */
    public Sonuc puanla(String kullanici, String sunucu, double saat, int gun,
                        boolean yurtDisi, int basarisiz, boolean yeniIp) {
        try {
            return http.post().uri("/puanla").body(Map.of("kullanici", kullanici, "sunucu", sunucu, "saat", saat,
                    "gun", gun, "yurt_disi", yurtDisi, "basarisiz", basarisiz, "yeni_ip", yeniIp))
                    .retrieve().body(Sonuc.class);
        } catch (Exception e) {
            LoggerFactory.getLogger(getClass()).warn("Anomali servisine ulaşılamadı: {}", e.getMessage());
            return null;
        }
    }

    public boolean hazir() {
        try { http.get().uri("/durum").retrieve().toBodilessEntity(); return true; }
        catch (Exception e) { return false; }
    }
}
