package com.nobetci.baglanti;

import com.fasterxml.jackson.databind.JsonNode;
import com.nobetci.Ayarlar;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.slf4j.*;
import org.springframework.stereotype.Component;

/**
 * Wazuh bağlantısı. Uyarılar Wazuh indexer'dan okunur, engelleme komutu Wazuh sunucu API'sine
 * (active response, firewall-drop) gönderilir.
 */
@Component
public class WazuhApi {
    private static final Logger log = LoggerFactory.getLogger(WazuhApi.class);
    private final Ayarlar.Wazuh w;

    public WazuhApi(Ayarlar a) { w = a.wazuh(); }

    public boolean okumaBagli() { return Ayarlar.dolu(w.indexerUrl()); }
    public boolean mudahaleBagli() { return Ayarlar.dolu(w.apiUrl()); }

    /** Verilen andan sonraki uyarılar, eskiden yeniye. */
    public List<JsonNode> uyarilar(String sonra) {
        Map<String, Object> sorgu = Map.of("size", 200, "sort", List.of(Map.of("timestamp", "asc")),
                "query", Map.of("range", Map.of("timestamp", Map.of("gte", sonra))));
        JsonNode c = Http.istemci(w.indexerUrl(), 10).post().uri("/wazuh-alerts-*/_search")
                .header("Authorization", temel(w.indexerKullanici(), w.indexerParola()))
                .body(sorgu).retrieve().body(JsonNode.class);
        List<JsonNode> liste = new ArrayList<>();
        c.path("hits").path("hits").forEach(h -> liste.add(h.path("_source")));
        return liste;
    }

    public boolean ipEngelle(String ajanNo, String ip) { return komut(ajanNo, ip, "add"); }
    public boolean ipEngeliKaldir(String ajanNo, String ip) { return komut(ajanNo, ip, "delete"); }

    private boolean komut(String ajanNo, String ip, String islem) {
        // Adres komuta girmeden önce gerçekten bir IP olduğu doğrulanır.
        if (!ip.matches("[0-9a-fA-F.:]{3,45}")) return false;
        try {
            var http = Http.istemci(w.apiUrl(), 10);
            String anahtar = http.post().uri("/security/user/authenticate?raw=true")
                    .header("Authorization", temel(w.apiKullanici(), w.apiParola())).retrieve().body(String.class);
            JsonNode c = http.put().uri("/active-response?agents_list={a}", ajanNo)
                    .header("Authorization", "Bearer " + anahtar)
                    .body(Map.of("command", "!firewall-drop", "arguments", List.of(islem),
                            "alert", Map.of("data", Map.of("srcip", ip))))
                    .retrieve().body(JsonNode.class);
            return c.path("data").path("total_affected_items").asInt() > 0;
        } catch (Exception e) {
            log.warn("Wazuh komutu gönderilemedi: {}", e.getMessage());
            return false;
        }
    }

    private static String temel(String k, String p) {
        return "Basic " + Base64.getEncoder().encodeToString((k + ":" + p).getBytes(StandardCharsets.UTF_8));
    }
}
