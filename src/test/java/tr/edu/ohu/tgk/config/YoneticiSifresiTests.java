package tr.edu.ohu.tgk.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

import tr.edu.ohu.tgk.TgkApplication;

class YoneticiSifresiTests {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void sifreVerilmezseReddedilir(String sifre) {
        assertThatThrownBy(() -> SecurityConfig.yoneticiSifresiniDogrula(sifre))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ADMIN_PASSWORD");
    }

    @Test
    void kisaSifreReddedilir() {
        assertThatThrownBy(() -> SecurityConfig.yoneticiSifresiniDogrula("Kisa-Sifre1"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("en az 12");
    }

    @Test
    void eskiVarsayilanSifreReddedilir() {
        assertThatThrownBy(() -> SecurityConfig.yoneticiSifresiniDogrula("Tgk2026!GucluSifre"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("eski varsayılan");
    }

    @Test
    void yeterliSifreKabulEdilir() {
        assertThatCode(() -> SecurityConfig.yoneticiSifresiniDogrula("Yeni-Guclu-Sifre-2026"))
                .doesNotThrowAnyException();
    }

    @Test
    void sifreVerilmedenUygulamaAcilmaz() {
        // ADMIN_PASSWORD ortamda tanımlıysa bu test anlamsızlaşır; boş değeri açıkça veriyoruz.
        SpringApplication app = new SpringApplication(TgkApplication.class);
        Throwable hata = null;
        try (ConfigurableApplicationContext ctx = app.run(
                "--app.admin.password=",
                "--server.port=0",
                "--spring.datasource.url=jdbc:h2:mem:sifretest;DB_CLOSE_DELAY=-1")) {
            // buraya gelinmemeli
        } catch (Throwable t) {
            hata = t;
        }
        assertThat(hata).as("şifresiz uygulama açılmamalı").isNotNull();
        Throwable kok = java.util.Objects.requireNonNull(hata);
        while (kok.getCause() != null) kok = kok.getCause();
        assertThat(kok).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Yönetici şifresi tanımlı değil");
    }
}
