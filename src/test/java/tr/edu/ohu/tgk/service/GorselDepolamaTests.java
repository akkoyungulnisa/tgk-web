package tr.edu.ohu.tgk.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import tr.edu.ohu.tgk.service.GorselDepolama.GecersizGorselException;
import tr.edu.ohu.tgk.service.GorselDepolama.GorselTuru;

class GorselDepolamaTests {

    static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 13, 'I', 'H', 'D', 'R'};
    static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I', 'F'};
    static final byte[] GIF = "GIF89a\u0001\u0000\u0001\u0000".getBytes(StandardCharsets.ISO_8859_1);
    static final byte[] WEBP = "RIFF\u0024\u0000\u0000\u0000WEBPVP8 ".getBytes(StandardCharsets.ISO_8859_1);

    @TempDir
    Path klasor;

    private GorselDepolama depolama() {
        return new GorselDepolama(klasor.toString());
    }

    @Test
    void desteklenenTurlerImzadanTespitEdilir() {
        assertThat(GorselDepolama.turuTespitEt(PNG)).contains(GorselTuru.PNG);
        assertThat(GorselDepolama.turuTespitEt(JPEG)).contains(GorselTuru.JPEG);
        assertThat(GorselDepolama.turuTespitEt(GIF)).contains(GorselTuru.GIF);
        assertThat(GorselDepolama.turuTespitEt(WEBP)).contains(GorselTuru.WEBP);
    }

    @Test
    void gorselOlmayanIcerikTespitEdilmez() {
        assertThat(GorselDepolama.turuTespitEt("<html><script>alert(1)</script>".getBytes())).isEmpty();
        assertThat(GorselDepolama.turuTespitEt("<svg xmlns=\"http://www.w3.org/2000/svg\" onload=\"alert(1)\"/>".getBytes())).isEmpty();
        assertThat(GorselDepolama.turuTespitEt(new byte[0])).isEmpty();
        assertThat(GorselDepolama.turuTespitEt(Arrays.copyOf(PNG, 4))).as("kesik PNG imzası").isEmpty();
    }

    @Test
    void uzantiIstemcidenDegilIcerikten() throws Exception {
        // İstemci "saldiri.html" ve "text/html" dese de içerik PNG ise .png olarak kaydedilir
        String ad = depolama().kaydet(new MockMultipartFile("dosya", "saldiri.html", "text/html", PNG), "galeri");
        assertThat(ad).matches("galeri-[0-9a-f-]{36}\\.png");
        assertThat(Files.readAllBytes(klasor.resolve(ad))).isEqualTo(PNG);
    }

    @Test
    void gorselGibiGorunenHtmlReddedilir() {
        // Eski kodun kabul ettiği saldırı: Content-Type image/png, içerik HTML
        MockMultipartFile sahte = new MockMultipartFile("dosya", "foto.png", "image/png",
                "<html><script>alert(document.cookie)</script></html>".getBytes());
        assertThatThrownBy(() -> depolama().kaydet(sahte, "galeri")).isInstanceOf(GecersizGorselException.class);
    }

    @Test
    void svgReddedilir() {
        MockMultipartFile svg = new MockMultipartFile("dosya", "logo.svg", "image/svg+xml",
                "<svg xmlns=\"http://www.w3.org/2000/svg\"><script>alert(1)</script></svg>".getBytes());
        assertThatThrownBy(() -> depolama().kaydet(svg, "isbirligi")).isInstanceOf(GecersizGorselException.class);
    }

    @Test
    void bosDosyaReddedilir() {
        assertThatThrownBy(() -> depolama().kaydet(new MockMultipartFile("dosya", "a.png", "image/png", new byte[0]), "ekip"))
                .isInstanceOf(GecersizGorselException.class);
    }

    @Test
    void reddedilenDosyaDiskeYazilmaz() throws Exception {
        try {
            depolama().kaydet(new MockMultipartFile("dosya", "x.png", "image/png", "<html>".getBytes()), "galeri");
        } catch (GecersizGorselException beklenen) {
            // beklenen
        }
        try (var dosyalar = Files.list(klasor)) {
            assertThat(dosyalar).isEmpty();
        }
    }

    @Test
    void silmeKlasorDisinaCikamaz() throws Exception {
        Path disaridaki = Files.createTempFile("tgk-dokunulmamali", ".txt");
        try {
            depolama().sil("../" + disaridaki.getFileName());
            depolama().sil(disaridaki.toAbsolutePath().toString());
            assertThat(disaridaki).exists();
        } finally {
            Files.deleteIfExists(disaridaki);
        }
    }

    @Test
    void kayitliGorselSilinir() throws Exception {
        GorselDepolama d = depolama();
        String ad = d.kaydet(new MockMultipartFile("dosya", "a.jpg", "image/jpeg", JPEG), "ekip");
        assertThat(klasor.resolve(ad)).exists();
        d.sil(ad);
        assertThat(klasor.resolve(ad)).doesNotExist();
    }
}
