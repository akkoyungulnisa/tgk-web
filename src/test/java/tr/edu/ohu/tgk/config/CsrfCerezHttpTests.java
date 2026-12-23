package tr.edu.ohu.tgk.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Tarayıcının yaptığını gerçek HTTP üzerinden tekrarlar: sayfayı açıp XSRF-TOKEN çerezini alır,
 * sonra bu token'ı X-XSRF-TOKEN başlığıyla geri gönderir.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "app.admin.password=Test-Yonetici-Sifresi-2026",
        "spring.datasource.url=jdbc:h2:mem:csrfhttptest;DB_CLOSE_DELAY=-1"
})
class CsrfCerezHttpTests {

    private static final String ILETISIM_JSON =
            "{\"adSoyad\":\"Test\",\"email\":\"t@example.com\",\"konu\":\"Soru\",\"mesaj\":\"Merhaba\"}";

    @LocalServerPort
    private int port;

    private final HttpClient client = HttpClient.newHttpClient();

    private HttpResponse<String> gonder(HttpRequest istek) throws Exception {
        return client.send(istek, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void sayfaCereziVerirVeTokenIleIstekKabulEdilir() throws Exception {
        HttpResponse<String> sayfa = gonder(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/index.html")).build());
        assertThat(sayfa.statusCode()).isEqualTo(200);

        String cerez = sayfa.headers().allValues("Set-Cookie").stream()
                .filter(c -> c.startsWith("XSRF-TOKEN=")).findFirst().orElseThrow();
        // JS'in okuyabilmesi için HttpOnly olmamalı
        assertThat(cerez).doesNotContainIgnoringCase("HttpOnly");
        String token = cerez.substring("XSRF-TOKEN=".length(), cerez.indexOf(';'));
        assertThat(token).isNotBlank();

        URI iletisim = URI.create("http://localhost:" + port + "/api/iletisim");

        HttpResponse<String> tokensiz = gonder(HttpRequest.newBuilder(iletisim)
                .header("Content-Type", "application/json")
                .header("Cookie", "XSRF-TOKEN=" + token)
                .POST(HttpRequest.BodyPublishers.ofString(ILETISIM_JSON)).build());
        assertThat(tokensiz.statusCode()).as("başlık yoksa reddedilmeli").isEqualTo(403);

        HttpResponse<String> sahte = gonder(HttpRequest.newBuilder(iletisim)
                .header("Content-Type", "application/json")
                .header("Cookie", "XSRF-TOKEN=" + token)
                .header("X-XSRF-TOKEN", "sahte-token")
                .POST(HttpRequest.BodyPublishers.ofString(ILETISIM_JSON)).build());
        assertThat(sahte.statusCode()).as("çerezle eşleşmeyen başlık reddedilmeli").isEqualTo(403);

        HttpResponse<String> dogru = gonder(HttpRequest.newBuilder(iletisim)
                .header("Content-Type", "application/json")
                .header("Cookie", "XSRF-TOKEN=" + token)
                .header("X-XSRF-TOKEN", token)
                .POST(HttpRequest.BodyPublishers.ofString(ILETISIM_JSON)).build());
        assertThat(dogru.statusCode()).as("doğru token kabul edilmeli").isEqualTo(200);
    }
}
