package tr.edu.ohu.tgk.config;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "app.admin.username=testadmin",
        "app.admin.password=Test-Yonetici-Sifresi-2026",
        "spring.datasource.url=jdbc:h2:mem:guvenliktest;DB_CLOSE_DELAY=-1",
        "app.upload.dir=${java.io.tmpdir}/tgk-test-uploads"
})
@AutoConfigureMockMvc
class GuvenlikKurallariTests {

    private static final String ETKINLIK_JSON = "{\"baslik\":\"Test\",\"tur\":\"Etkinlik\",\"tarih\":\"2027-01-01\"}";
    private static final String ILETISIM_JSON =
            "{\"adSoyad\":\"Test\",\"email\":\"t@example.com\",\"konu\":\"Soru\",\"mesaj\":\"Merhaba\"}";

    @Autowired
    private MockMvc mvc;

    // ---------- CSRF ----------

    // Çerezin gerçekten gönderildiği CsrfCerezHttpTests'te gerçek sunucuyla test ediliyor
    // (spring-security-test, MockMvc'de CSRF deposunu çerez yazmayan bir test deposuyla değiştirir).

    @Test
    void yoneticiIstegiCsrfTokenOlmadanReddedilir() throws Exception {
        mvc.perform(post("/api/etkinlikler").with(user("testadmin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(ETKINLIK_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void yoneticiIstegiCsrfTokenIleKabulEdilir() throws Exception {
        mvc.perform(post("/api/etkinlikler").with(user("testadmin").roles("ADMIN")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(ETKINLIK_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void silmeIstegiCsrfTokenOlmadanReddedilir() throws Exception {
        mvc.perform(delete("/api/etkinlikler/999").with(user("testadmin").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void sahteCsrfTokenReddedilir() throws Exception {
        mvc.perform(post("/api/etkinlikler").with(user("testadmin").roles("ADMIN")).with(csrf().useInvalidToken())
                        .contentType(MediaType.APPLICATION_JSON).content(ETKINLIK_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void iletisimFormuCsrfTokenIsterVeTokenIleCalisir() throws Exception {
        mvc.perform(post("/api/iletisim").contentType(MediaType.APPLICATION_JSON).content(ILETISIM_JSON))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/iletisim").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(ILETISIM_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void girisCsrfTokenOlmadanReddedilir() throws Exception {
        mvc.perform(post("/api/auth/login").param("username", "testadmin").param("password", "Test-Yonetici-Sifresi-2026"))
                .andExpect(status().isForbidden());
    }

    @Test
    void girisCsrfTokenIleCalisir() throws Exception {
        mvc.perform(post("/api/auth/login").with(csrf())
                        .param("username", "testadmin").param("password", "Test-Yonetici-Sifresi-2026"))
                .andExpect(redirectedUrl("/admin.html"));
    }

    @Test
    void cikisCsrfTokenOlmadanYapilamaz() throws Exception {
        mvc.perform(post("/api/auth/logout").with(user("testadmin").roles("ADMIN")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/logout").with(user("testadmin").roles("ADMIN")).with(csrf()))
                .andExpect(redirectedUrl("/index.html"));
    }

    // ---------- İzin listesi (anyRequest().denyAll()) ----------

    @Test
    void herkeseAcikSayfalarVeApiErisilebilir() throws Exception {
        for (String yol : new String[] {"/", "/index.html", "/admin-giris.html", "/style.css", "/app.js", "/csrf.js",
                "/logo.jpg", "/api/etkinlikler", "/api/galeri", "/api/ekip", "/api/is-birlikleri"}) {
            mvc.perform(get(yol)).andExpect(status().isOk());
        }
    }

    @Test
    void yoneticiSayfalariGirisIster() throws Exception {
        mvc.perform(get("/admin.html")).andExpect(redirectedUrl("/admin-giris.html"));
        mvc.perform(get("/api/iletisim")).andExpect(redirectedUrl("/admin-giris.html"));
        mvc.perform(get("/admin.html").with(user("testadmin").roles("ADMIN"))).andExpect(status().isOk());
    }

    @Test
    void listedeOlmayanIstekReddedilir() throws Exception {
        // Eskiden anyRequest().permitAll() ile açıktı; şimdi giriş yapmış yönetici için bile kapalı
        for (String yol : new String[] {"/h2-console", "/actuator", "/gizli-dosya.txt"}) {
            mvc.perform(get(yol)).andExpect(redirectedUrl("/admin-giris.html"));
            mvc.perform(get(yol).with(user("testadmin").roles("ADMIN"))).andExpect(status().isForbidden());
        }
        mvc.perform(put("/api/etkinlikler/1").with(user("testadmin").roles("ADMIN")).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void yoneticiOlmayanKullaniciYazamaz() throws Exception {
        mvc.perform(post("/api/etkinlikler").with(user("ziyaretci").roles("USER")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(ETKINLIK_JSON))
                .andExpect(status().isForbidden());
    }
}
