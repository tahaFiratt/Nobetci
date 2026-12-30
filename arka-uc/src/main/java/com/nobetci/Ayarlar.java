package com.nobetci;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** application.yml içindeki "nobetci" bölümünün Java karşılığı. */
@ConfigurationProperties("nobetci")
public record Ayarlar(String firma, int bildirimEsigi, int otomatikEngelEsigi, int birlestirmeDakika,
                      Parola parola, String totpAnahtari, String mlUrl, Llm llm, Telegram telegram,
                      Eposta eposta, Wazuh wazuh) {
    public record Parola(String murat, String ayten) {}
    public record Llm(String url, String anahtar, String model) {}
    public record Telegram(String url, String token, String sohbet) {}
    public record Eposta(String gonderen, String murat, String ayten) {}
    public record Wazuh(String indexerUrl, String indexerKullanici, String indexerParola,
                        String apiUrl, String apiKullanici, String apiParola, String ulke) {}

    public static boolean dolu(String s) { return s != null && !s.isBlank(); }
}
