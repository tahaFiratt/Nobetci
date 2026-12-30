package com.nobetci.baglanti;

import com.fasterxml.jackson.databind.JsonNode;
import com.nobetci.Ayarlar;
import java.util.*;
import org.springframework.stereotype.Component;

/** Telegram Bot API'sinin kullandığımız dört metodu. */
@Component
public class TelegramApi {
    private final Ayarlar.Telegram t;

    public TelegramApi(Ayarlar a) { t = a.telegram(); }

    public boolean tokenVar() { return Ayarlar.dolu(t.token()); }
    public boolean bagli() { return tokenVar() && Ayarlar.dolu(t.sohbet()); }
    public String sohbet() { return t.sohbet(); }

    public JsonNode gonder(String sohbet, String metin, List<Map<String, String>> dugmeler) {
        Map<String, Object> g = new HashMap<>(Map.of("chat_id", sohbet, "text", metin));
        if (!dugmeler.isEmpty()) g.put("reply_markup", Map.of("inline_keyboard", List.of(dugmeler)));
        return cagir("sendMessage", g, 10);
    }
    public void dugmeleriKaldir(String sohbet, long mesajNo) {
        cagir("editMessageReplyMarkup", Map.of("chat_id", sohbet, "message_id", mesajNo), 10);
    }
    public void dokunusuYanitla(String no, String metin) {
        cagir("answerCallbackQuery", Map.of("callback_query_id", no, "text", metin), 10);
    }
    /** Yeni mesaj ya da düğme dokunuşu gelene kadar en çok 20 saniye bekler. */
    public JsonNode yenilikler(long sira) {
        return cagir("getUpdates", Map.of("offset", sira, "timeout", 20), 30);
    }

    private JsonNode cagir(String metot, Map<String, Object> govde, int saniye) {
        try {
            return Http.istemci(t.url(), saniye).post().uri("/bot" + t.token() + "/" + metot)
                    .body(govde).retrieve().body(JsonNode.class).path("result");
        } catch (Exception e) {
            // Hata metninde adres, adreste de bot anahtarı olabilir; günlüğe sızmasın.
            throw new IllegalStateException(String.valueOf(e.getMessage()).replace(t.token(), "***"));
        }
    }
}
