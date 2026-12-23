package tr.edu.ohu.tgk.config;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = {
        "app.admin.password=Test-Yonetici-Sifresi-2026",
        "spring.datasource.url=jdbc:h2:mem:yuklemetest;DB_CLOSE_DELAY=-1",
        "app.upload.dir=${java.io.tmpdir}/tgk-yukleme-guvenligi-test"
})
@AutoConfigureMockMvc
class YuklemeGuvenligiTests {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 13, 'I', 'H', 'D', 'R'};
    private static final byte[] HTML = "<html><script>alert(document.cookie)</script></html>".getBytes();

    @Autowired
    private MockMvc mvc;

    @Value("${app.upload.dir}")
    private String uploadDir;

    private MvcResult galeriyeYukle(MockMultipartFile dosya, int beklenenDurum) throws Exception {
        return mvc.perform(multipart("/api/galeri/yukle").file(dosya)
                        .param("baslik", "Test").param("kategori", "Test").param("tarih", "2026-12-23")
                        .with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().is(beklenenDurum))
                .andReturn();
    }

    @Test
    void gercekGorselYuklenirVeIcerigeGoreUzantiAlir() throws Exception {
        // İstemci dosya adını .html verse de kayıt .png olur
        MvcResult sonuc = galeriyeYukle(new MockMultipartFile("dosya", "saldiri.html", "image/png", PNG), 200);
        String url = com.jayway.jsonpath.JsonPath.read(sonuc.getResponse().getContentAsString(), "$.resimUrl");
        org.assertj.core.api.Assertions.assertThat(url).matches("/uploads/galeri-[0-9a-f-]{36}\\.png");

        mvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("image/png")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Content-Security-Policy", "default-src 'none'; sandbox"));
    }

    @Test
    void resimGibiBildirilenHtmlReddedilir() throws Exception {
        galeriyeYukle(new MockMultipartFile("dosya", "foto.png", "image/png", HTML), 400);
    }

    @Test
    void svgReddedilir() throws Exception {
        galeriyeYukle(new MockMultipartFile("dosya", "logo.svg", "image/svg+xml",
                "<svg xmlns=\"http://www.w3.org/2000/svg\" onload=\"alert(1)\"/>".getBytes()), 400);
    }

    @Test
    void ekipVeIsBirligiYuklemeleriDeDogrulanir() throws Exception {
        mvc.perform(multipart("/api/ekip").file(new MockMultipartFile("dosya", "a.png", "image/png", HTML))
                        .param("adSoyad", "Test").param("gorev", "Test")
                        .with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("JPEG, PNG, GIF veya WebP")));
        mvc.perform(multipart("/api/is-birlikleri").file(new MockMultipartFile("dosya", "a.png", "image/png", HTML))
                        .param("kurumAdi", "Test")
                        .with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().isBadRequest());

        // Geçerli logo kabul edilir ve sunucu uzantısıyla kaydedilir
        mvc.perform(multipart("/api/is-birlikleri").file(new MockMultipartFile("dosya", "logo.exe", "application/octet-stream", PNG))
                        .param("kurumAdi", "Test")
                        .with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.logoUrl", matchesPattern("/uploads/isbirligi-[0-9a-f-]{36}\\.png")));
    }

    @Test
    void cokBuyukDosya413Doner() throws Exception {
        // MockMvc multipart boyut sınırını uygulamaz; istisnanın 413'e çevrildiğini doğrudan deniyoruz
        org.assertj.core.api.Assertions.assertThat(
                new YuklemeHataYonetimi().cokBuyuk(new org.springframework.web.multipart.MaxUploadSizeExceededException(10))
                        .getStatusCode().value()).isEqualTo(413);
    }

    @Test
    void klasordekiGorselOlmayanDosyalarSunulmaz() throws Exception {
        // Bu düzeltmeden önce yüklenmiş olabilecek dosyaları taklit ediyoruz
        Path klasor = Paths.get(uploadDir);
        Files.createDirectories(klasor);
        Files.write(klasor.resolve("eski-saldiri.html"), HTML);
        Files.write(klasor.resolve("eski-logo.svg"), "<svg onload=\"alert(1)\"/>".getBytes());
        Files.write(klasor.resolve("eski-foto.jpeg"), new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});
        try {
            mvc.perform(get("/uploads/eski-saldiri.html")).andExpect(status().isNotFound());
            mvc.perform(get("/uploads/eski-logo.svg")).andExpect(status().isNotFound());
            mvc.perform(get("/uploads/ESKI-SALDIRI.HTML")).andExpect(status().isNotFound());
            mvc.perform(get("/uploads/eski-foto.jpeg")).andExpect(status().isOk());
        } finally {
            Files.deleteIfExists(klasor.resolve("eski-saldiri.html"));
            Files.deleteIfExists(klasor.resolve("eski-logo.svg"));
            Files.deleteIfExists(klasor.resolve("eski-foto.jpeg"));
        }
    }
}
