package com.nobetci.web;

import com.nobetci.Ayarlar;
import org.springframework.context.annotation.*;
import org.springframework.http.*;
import org.springframework.security.authentication.*;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.csrf.*;

/** Kim neyi görebilir? Murat (BT) olayları yönetir, Ayten Hanım (YONETICI) yalnızca okur. */
@Configuration
public class GuvenlikAyari {
    @Bean
    PasswordEncoder parolaKodlayici() { return new BCryptPasswordEncoder(); }

    @Bean
    UserDetailsService kullanicilar(Ayarlar a, PasswordEncoder k) {
        return new InMemoryUserDetailsManager(
                User.withUsername("murat").password(k.encode(a.parola().murat())).roles("BT").build(),
                User.withUsername("ayten").password(k.encode(a.parola().ayten())).roles("YONETICI").build());
    }

    @Bean
    AuthenticationManager dogrulayici(UserDetailsService u, PasswordEncoder k) {
        DaoAuthenticationProvider p = new DaoAuthenticationProvider(u);
        p.setPasswordEncoder(k);
        return new ProviderManager(p);
    }

    @Bean
    SecurityFilterChain kurallar(HttpSecurity http) throws Exception {
        CsrfTokenRequestAttributeHandler csrf = new CsrfTokenRequestAttributeHandler();
        csrf.setCsrfRequestAttributeName(null); // çerez her istekte yazılsın
        return http
                .csrf(c -> c.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse()).csrfTokenRequestHandler(csrf))
                .authorizeHttpRequests(y -> y
                        .requestMatchers("/api/giris", "/api/ben", "/api/cikis").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/**").authenticated()
                        .requestMatchers("/api/**").hasRole("BT")
                        .anyRequest().permitAll()) // yalnızca panonun kendi dosyaları
                .exceptionHandling(h -> h.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .logout(c -> c.disable())
                .build();
    }
}
