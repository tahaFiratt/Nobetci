package com.nobetci.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nobetci.KkRapor;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:yetki;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.main.banner-mode=off", "logging.level.root=ERROR"})
@AutoConfigureMockMvc
@ExtendWith(KkRapor.class)
class YetkiTest {
    @Autowired MockMvc web;

    @Test @DisplayName("KK-11 Genel müdür olayları görür ama müdahale edemez")
    void yoneticiYalnizcaOkur() throws Exception {
        web.perform(get("/api/pano").with(user("ayten").roles("YONETICI"))).andExpect(status().isOk());
        web.perform(post("/api/olaylar/1/kilitle").with(user("ayten").roles("YONETICI")).with(csrf())).andExpect(status().isForbidden());
    }

    @Test @DisplayName("KK-11 Giriş yapmayan kimse olayları göremez")
    void girissiz() throws Exception {
        web.perform(get("/api/pano")).andExpect(status().isUnauthorized());
    }
}
