package com.nobetci.islem;

import com.fasterxml.jackson.databind.JsonNode;
import com.nobetci.baglanti.TelegramApi;
import com.nobetci.model.Depolar;
import java.util.List;
import org.slf4j.*;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Telefondaki düğme dokunuşlarını dinler. Yalnızca .env'de yazan sohbetten gelen onayı kabul eder. */
@Component
public class TelegramDinleyici {
    private static final Logger log = LoggerFactory.getLogger(TelegramDinleyici.class);
    private final TelegramApi api;
    private final Depolar.Olaylar olaylar;
    private final MudahaleServisi mudahale;

    public TelegramDinleyici(TelegramApi api, Depolar.Olaylar olaylar, MudahaleServisi mudahale) {
        this.api = api; this.olaylar = olaylar; this.mudahale = mudahale;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void basla() {
        if (!api.tokenVar()) return;
        Thread t = new Thread(this::dinle, "telegram");
        t.setDaemon(true);
        t.start();
    }

    private void dinle() {
        long sira = 0;
        while (true) {
            try {
                for (JsonNode y : api.yenilikler(sira)) {
                    sira = y.path("update_id").asLong() + 1;
                    try { isle(y); } catch (Exception e) { log.warn("Telegram isteği işlenemedi: {}", e.getMessage()); }
                }
            } catch (Exception e) {
                log.warn("Telegram'a ulaşılamadı, 5 saniye sonra yeniden denenecek: {}", e.getMessage());
                try { Thread.sleep(5000); } catch (InterruptedException i) { return; }
            }
        }
    }

    void isle(JsonNode y) {
        if (y.has("message")) {
            String sohbet = y.at("/message/chat/id").asText();
            if (y.at("/message/text").asText().startsWith("/start"))
                api.gonder(sohbet, sohbet.equals(api.sohbet()) ? "Nöbetçi bağlı. Önemli bir olay olursa buraya yazacağım."
                        : "Sohbet numaranız: " + sohbet + "\n.env dosyasında TELEGRAM_SOHBET= satırına yazıp uygulamayı yeniden başlatın.", List.of());
            return;
        }
        JsonNode d = y.path("callback_query");
        if (d.isMissingNode()) return;
        String sohbet = d.at("/message/chat/id").asText(), no = d.path("id").asText();
        if (!sohbet.equals(api.sohbet())) { api.dokunusuYanitla(no, "Bu işlem için yetkiniz yok."); return; }
        String[] p = d.path("data").asText().split(":");
        var o = olaylar.findById(Long.parseLong(p[1])).orElse(null);
        if (o == null || !o.acik) { api.dokunusuYanitla(no, "Bu olay artık açık değil."); return; }
        String sonuc = switch (p[0]) {
            case "kilitle" -> { mudahale.hesapKilitle(o, "Murat", "Telegram"); yield "Hesap kilitlendi: " + o.kullanici; }
            case "engelle" -> { mudahale.ipEngelle(o, null, "Murat", "Telegram"); yield "IP engellendi: " + o.kaynakIp; }
            case "benim" -> { mudahale.girisBenim(o, "Murat", "Telegram"); yield "Giriş onaylandı, önlemler geri alındı."; }
            default -> "Bilinmeyen işlem";
        };
        api.dokunusuYanitla(no, sonuc);
        api.dugmeleriKaldir(sohbet, d.at("/message/message_id").asLong());
        api.gonder(sohbet, "✓ " + sonuc + (o.ornekVeri ? " (simülasyon)" : ""), List.of());
    }
}
