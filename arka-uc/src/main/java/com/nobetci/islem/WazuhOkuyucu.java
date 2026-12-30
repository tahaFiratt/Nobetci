package com.nobetci.islem;

import com.nobetci.baglanti.WazuhApi;
import java.time.Instant;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Wazuh bağlıysa 10 saniyede bir yeni uyarıları çeker. */
@Component
public class WazuhOkuyucu {
    private final WazuhApi api;
    private final OlayServisi olaylar;
    private String sonra = Instant.now().toString();

    public WazuhOkuyucu(WazuhApi api, OlayServisi olaylar) { this.api = api; this.olaylar = olaylar; }

    @Scheduled(fixedDelay = 10_000)
    public void cek() {
        if (!api.okumaBagli()) return;
        try {
            var liste = api.uyarilar(sonra);
            if (liste.isEmpty()) return;
            olaylar.isle(liste, false);
            sonra = liste.get(liste.size() - 1).path("timestamp").asText(sonra);
        } catch (Exception e) {
            LoggerFactory.getLogger(getClass()).warn("Wazuh'tan uyarı alınamadı: {}", e.getMessage());
        }
    }
}
