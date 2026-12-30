package com.nobetci.web;

import com.nobetci.Ayarlar;
import jakarta.servlet.http.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.*;
import org.springframework.security.authentication.*;
import org.springframework.security.core.*;
import org.springframework.security.core.context.*;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.*;

/** Oturum açma, kapatma ve "ben kimim". */
@RestController
@RequestMapping("/api")
public class GirisApi {
    public record Istek(String kullanici, String parola, String kod) {}
    private record Deneme(int sayi, Instant son) {}

    private final AuthenticationManager dogrulayici;
    private final Ayarlar ayarlar;
    private final Map<String, Deneme> denemeler = new ConcurrentHashMap<>();
    private final HttpSessionSecurityContextRepository depo = new HttpSessionSecurityContextRepository();

    public GirisApi(AuthenticationManager d, Ayarlar a) { dogrulayici = d; ayarlar = a; }

    @PostMapping("/giris")
    public ResponseEntity<?> giris(@RequestBody Istek i, HttpServletRequest istek, HttpServletResponse cevap) {
        String ad = String.valueOf(i.kullanici()).trim().toLowerCase(Locale.ROOT);
        // Nöbetçi'nin kendisi de parola denemesine karşı korunur: 5 yanlıştan sonra 1 dakika bekletir.
        String adres = istek.getRemoteAddr();
        Deneme d = denemeler.get(adres);
        if (d != null && d.sayi() >= 5 && d.son().plusSeconds(60).isAfter(Instant.now()))
            return hata(429, "Çok fazla yanlış deneme. 1 dakika sonra tekrar deneyin.");
        Authentication a;
        try {
            a = dogrulayici.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(ad, String.valueOf(i.parola())));
        } catch (AuthenticationException e) {
            yanlis(adres);
            return hata(401, "Kullanıcı adı ya da parola yanlış.");
        }
        if (ad.equals("murat") && Ayarlar.dolu(ayarlar.totpAnahtari())) {
            if (!Ayarlar.dolu(i.kod())) return ResponseEntity.status(401).body(Map.of("kodGerekli", true));
            if (!Totp.dogru(ayarlar.totpAnahtari(), i.kod(), Instant.now().getEpochSecond())) {
                yanlis(adres);
                return hata(401, "Doğrulama kodu yanlış.");
            }
        }
        denemeler.remove(adres);
        if (istek.getSession(false) != null) istek.changeSessionId(); // oturum sabitleme saldırısına karşı
        SecurityContext c = SecurityContextHolder.createEmptyContext();
        c.setAuthentication(a);
        SecurityContextHolder.setContext(c);
        depo.saveContext(c, istek, cevap);
        return ResponseEntity.ok(kimlik(a));
    }

    private void yanlis(String adres) {
        denemeler.merge(adres, new Deneme(1, Instant.now()), (x, y) ->
                x.son().plusSeconds(60).isBefore(Instant.now()) ? y : new Deneme(x.sayi() + 1, Instant.now()));
    }

    @PostMapping("/cikis")
    public void cikis(HttpServletRequest istek) { HttpSession o = istek.getSession(false); if (o != null) o.invalidate(); }

    @GetMapping("/ben")
    public Map<String, Object> ben(Authentication a) {
        return a == null || a instanceof AnonymousAuthenticationToken ? Map.of() : kimlik(a);
    }

    private Map<String, Object> kimlik(Authentication a) {
        boolean bt = a.getAuthorities().stream().anyMatch(y -> y.getAuthority().equals("ROLE_BT"));
        return Map.of("ad", bt ? "Murat" : "Ayten Hanım", "bt", bt, "firma", ayarlar.firma());
    }
    private static ResponseEntity<?> hata(int kod, String metin) { return ResponseEntity.status(kod).body(Map.of("hata", metin)); }
}
