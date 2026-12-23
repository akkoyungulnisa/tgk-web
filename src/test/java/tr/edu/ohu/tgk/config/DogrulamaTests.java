package tr.edu.ohu.tgk.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import tr.edu.ohu.tgk.model.EtkinlikDuyuru;
import tr.edu.ohu.tgk.model.IletisimMesaji;
import tr.edu.ohu.tgk.repository.EtkinlikDuyuruRepository;
import tr.edu.ohu.tgk.repository.IletisimMesajiRepository;

@SpringBootTest(properties = {
        "app.admin.password=Test-Yonetici-Sifresi-2026",
        "spring.datasource.url=jdbc:h2:mem:dogrulamatest;DB_CLOSE_DELAY=-1",
        "app.upload.dir=${java.io.tmpdir}/tgk-dogrulama-test"
})
@AutoConfigureMockMvc
class DogrulamaTests {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 13, 'I', 'H', 'D', 'R'};

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EtkinlikDuyuruRepository etkinlikler;

    @Autowired
    private IletisimMesajiRepository mesajlar;

    @Value("${app.upload.dir}")
    private String uploadDir;

    private static <B extends AbstractMockHttpServletRequestBuilder<B>> B yonetici(B istek) {
        return istek.with(user("admin").roles("ADMIN")).with(csrf());
    }

    private static MockHttpServletRequestBuilder etkinlikPost(String json) {
        return yonetici(post("/api/etkinlikler").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static MockHttpServletRequestBuilder iletisimPost(String json) {
        return post("/api/iletisim").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json);
    }

    // ---------- Etkinlik ----------

    @Test
    void etkinlikZorunluAlanlarKontrolEdilir() throws Exception {
        mvc.perform(etkinlikPost("{\"baslik\":\"   \",\"tur\":\"Etkinlik\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Başlık zorunludur.")))
                .andExpect(content().string(containsString("Tarih zorunludur.")));
    }

    @Test
    void etkinlikTuruVeLinkiKontrolEdilir() throws Exception {
        mvc.perform(etkinlikPost("{\"baslik\":\"A\",\"tur\":\"Parti\",\"tarih\":\"2027-01-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("'Etkinlik' veya 'Duyuru'")));
        mvc.perform(etkinlikPost("{\"baslik\":\"A\",\"tur\":\"Etkinlik\",\"tarih\":\"2027-01-01\",\"basvuruLinki\":\"javascript:alert(1)\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("http:// veya https://")));
    }

    @Test
    void etkinlikUzunlukSinirlariKontrolEdilir() throws Exception {
        String uzun = "a".repeat(1001);
        mvc.perform(etkinlikPost("{\"baslik\":\"A\",\"tur\":\"Etkinlik\",\"tarih\":\"2027-01-01\",\"aciklama\":\"" + uzun + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("en fazla 1000")));
        // Sınırın tam üstü değil, tam kendisi kabul edilir
        mvc.perform(etkinlikPost("{\"baslik\":\"A\",\"tur\":\"Etkinlik\",\"tarih\":\"2027-01-01\",\"aciklama\":\"" + "a".repeat(1000) + "\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void gecerliEtkinlikKaydedilirVeMetinlerTemizlenir() throws Exception {
        mvc.perform(etkinlikPost("{\"baslik\":\"  Atölye  \",\"tur\":\"Duyuru\",\"tarih\":\"2027-02-01\","
                        + "\"saat\":\"\",\"konum\":\"  \",\"basvuruLinki\":\"https://example.com/form\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.baslik").value("Atölye"))
                .andExpect(jsonPath("$.saat").doesNotExist())
                .andExpect(jsonPath("$.konum").doesNotExist())
                .andExpect(jsonPath("$.basvuruLinki").value("https://example.com/form"));
    }

    @Test
    void govdedekiIdIleMevcutEtkinlikEzilemez() throws Exception {
        EtkinlikDuyuru mevcut = new EtkinlikDuyuru();
        mevcut.setBaslik("Orijinal");
        mevcut.setTur("Etkinlik");
        mevcut.setTarih(LocalDate.of(2027, 1, 1));
        mevcut = etkinlikler.save(mevcut);
        long oncekiSayi = etkinlikler.count();

        mvc.perform(etkinlikPost("{\"id\":" + mevcut.getId() + ",\"baslik\":\"Ezildi\",\"tur\":\"Etkinlik\",\"tarih\":\"2027-01-01\"}"))
                .andExpect(status().isOk());

        assertThat(etkinlikler.findById(mevcut.getId())).get()
                .extracting(EtkinlikDuyuru::getBaslik).isEqualTo("Orijinal");
        assertThat(etkinlikler.count()).isEqualTo(oncekiSayi + 1);
    }

    @Test
    void okunamayanJson400Doner() throws Exception {
        mvc.perform(etkinlikPost("{\"baslik\":\"A\",\"tur\":\"Etkinlik\",\"tarih\":\"dün\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("okunamadı")));
        mvc.perform(etkinlikPost("{bozuk json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void gecersizKayitNumarasi400Doner() throws Exception {
        mvc.perform(yonetici(delete("/api/etkinlikler/abc")))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Geçersiz değer")));
    }

    // ---------- İletişim (herkese açık) ----------

    @Test
    void iletisimEpostaVeUzunlukKontrolEdilir() throws Exception {
        mvc.perform(iletisimPost("{\"adSoyad\":\"A\",\"email\":\"eposta-degil\",\"mesaj\":\"Merhaba\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Geçerli bir e-posta")));
        mvc.perform(iletisimPost("{\"adSoyad\":\"A\",\"email\":\"a@example.com\",\"mesaj\":\"" + "x".repeat(2001) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("en fazla 2000")));
        mvc.perform(iletisimPost("{\"adSoyad\":\"\",\"email\":\"\",\"mesaj\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Ad soyad zorunludur.")))
                .andExpect(content().string(containsString("E-posta zorunludur.")))
                .andExpect(content().string(containsString("Mesaj zorunludur.")));
    }

    @Test
    void iletisimGovdesindekiIdVeTarihYokSayilirVeKayitGeriDonmez() throws Exception {
        IletisimMesaji mevcut = new IletisimMesaji();
        mevcut.setAdSoyad("Gerçek Gönderen");
        mevcut.setEmail("gercek@example.com");
        mevcut.setMesaj("Orijinal mesaj");
        mevcut.setGonderimTarihi(LocalDateTime.of(2026, 1, 1, 10, 0));
        mevcut = mesajlar.save(mevcut);
        LocalDateTime once = LocalDateTime.now().minusSeconds(1);

        // Giriş yapmamış biri mevcut mesajın id'siyle ve sahte tarihle gönderiyor
        mvc.perform(iletisimPost("{\"id\":" + mevcut.getId() + ",\"adSoyad\":\"Saldırgan\",\"email\":\"s@example.com\","
                        + "\"mesaj\":\"Ezildi\",\"gonderimTarihi\":\"2000-01-01T00:00:00\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durum").value("alindi"))
                .andExpect(jsonPath("$.id").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist());

        assertThat(mesajlar.findById(mevcut.getId())).get()
                .extracting(IletisimMesaji::getMesaj).isEqualTo("Orijinal mesaj");
        IletisimMesaji yeni = mesajlar.findAll().stream()
                .filter(m -> "Ezildi".equals(m.getMesaj())).findFirst().orElseThrow();
        assertThat(yeni.getId()).isNotEqualTo(mevcut.getId());
        assertThat(yeni.getGonderimTarihi()).isAfter(once);
    }

    // ---------- Çok parçalı formlar ----------

    private static MockMultipartHttpServletRequestBuilder galeri() {
        return multipart("/api/galeri/yukle").file(new MockMultipartFile("dosya", "a.png", "image/png", PNG));
    }

    private long dosyaSayisi() throws Exception {
        Path klasor = Paths.get(uploadDir);
        if (!Files.exists(klasor)) return 0;
        try (var dosyalar = Files.list(klasor)) {
            return dosyalar.count();
        }
    }

    @Test
    void galeriAlanlariDosyaYazilmadanOnceDogrulanir() throws Exception {
        long once = dosyaSayisi();
        mvc.perform(yonetici(galeri().param("baslik", "").param("kategori", "Atölye").param("tarih", "2026-12-23")))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Fotoğraf başlığı zorunludur.")));
        mvc.perform(yonetici(galeri().param("baslik", "A").param("kategori", "Atölye").param("tarih", "geçen hafta")))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Tarih geçersiz biçimde.")));
        assertThat(dosyaSayisi()).as("reddedilen istekte diske dosya yazılmamalı").isEqualTo(once);

        mvc.perform(yonetici(galeri().param("baslik", "A").param("kategori", "Atölye").param("tarih", "2026-12-23")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tarih").value("2026-12-23"));
        assertThat(dosyaSayisi()).isEqualTo(once + 1);
    }

    @Test
    void galeriDosyasizReddedilir() throws Exception {
        mvc.perform(yonetici(multipart("/api/galeri/yukle").param("baslik", "A").param("kategori", "B").param("tarih", "2026-12-23")))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Dosya seçilmedi")));
    }

    @Test
    void ekipAlanlariDogrulanir() throws Exception {
        mvc.perform(yonetici(multipart("/api/ekip").param("adSoyad", "  ").param("gorev", "Başkan")))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Ad soyad zorunludur.")));
        mvc.perform(yonetici(multipart("/api/ekip").param("adSoyad", "A").param("gorev", "B")
                        .param("sosyalLink", "javascript:alert(1)")))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Profil linki")));
        mvc.perform(yonetici(multipart("/api/ekip").param("adSoyad", "A").param("gorev", "B").param("bolum", "")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bolum").doesNotExist());
    }

    @Test
    void isBirligiAlanlariDogrulanir() throws Exception {
        mvc.perform(yonetici(multipart("/api/is-birlikleri").param("kurumAdi", "k".repeat(256))))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Kurum adı en fazla 255")));
        mvc.perform(yonetici(multipart("/api/is-birlikleri").param("tur", "Sponsor")))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Kurum adı zorunludur.")));
    }
}
