package com.nobetci.baglanti;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Zaman aşımı ayarlı HTTP istemcisi: karşı servis cevap vermezse uygulama takılıp kalmaz. */
public final class Http {
    private Http() {}

    public static RestClient istemci(String adres, int saniye) {
        HttpClient h = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(Math.min(saniye, 5))).build();
        var fabrika = new JdkClientHttpRequestFactory(h);
        fabrika.setReadTimeout(Duration.ofSeconds(saniye));
        return RestClient.builder().baseUrl(adres).requestFactory(fabrika).build();
    }
}
