package tr.edu.ohu.tgk;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.h2.tools.RunScript;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

import tr.edu.ohu.tgk.model.EtkinlikDuyuru;
import tr.edu.ohu.tgk.repository.EtkinlikDuyuruRepository;

/**
 * Flyway geçişini gerçek uygulama açılışıyla test eder (Flyway + ddl-auto=validate birlikte).
 */
class MigrationTests {

    private static String yeniDbUrl() {
        return "jdbc:h2:mem:migration-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
    }

    private static ConfigurableApplicationContext uygulamayiAc(String dbUrl) {
        return new SpringApplication(TgkApplication.class).run(
                "--app.admin.password=Test-Yonetici-Sifresi-2026",
                "--server.port=0",
                "--spring.datasource.url=" + dbUrl,
                "--app.upload.dir=" + System.getProperty("java.io.tmpdir") + "/tgk-migration-test");
    }

    /** Flyway'den önce Hibernate'in oluşturduğu şemayı kurar (gerçek bir veritabanından alındı). */
    private static void hibernateSemasiniKur(Connection c) throws Exception {
        try (var okuyucu = new InputStreamReader(
                MigrationTests.class.getResourceAsStream("/db/hibernate-oncesi-sema.sql"), StandardCharsets.UTF_8)) {
            RunScript.execute(c, okuyucu);
        }
    }

    private static List<String> gecmis(Connection c) throws Exception {
        List<String> satirlar = new ArrayList<>();
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery(
                     // Flyway geçmiş tablosunun oluşturulduğunu gösteren "TABLE" kaydı dışındaki satırlar
                     "SELECT \"version\", \"type\", \"success\" FROM \"flyway_schema_history\""
                             + " WHERE \"type\" <> 'TABLE' ORDER BY \"installed_rank\"")) {
            while (rs.next()) {
                satirlar.add(rs.getString(1) + "/" + rs.getString(2) + "/" + rs.getBoolean(3));
            }
        }
        return satirlar;
    }

    private static int sayi(Connection c, String tablo) throws Exception {
        try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM " + tablo)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    @Test
    void bosVeritabanindaV1CalisirVeEntitylerleUyusur() throws Exception {
        String url = yeniDbUrl();
        // Açılış başarılıysa ddl-auto=validate şemayı entity'lerle uyumlu bulmuş demektir
        try (ConfigurableApplicationContext ctx = uygulamayiAc(url);
             Connection c = DriverManager.getConnection(url, "sa", "")) {
            assertThat(gecmis(c)).containsExactly("1/SQL/true");

            EtkinlikDuyuruRepository repo = ctx.getBean(EtkinlikDuyuruRepository.class);
            EtkinlikDuyuru e = new EtkinlikDuyuru();
            e.setBaslik("Yeni");
            assertThat(repo.save(e).getId()).isNotNull();
        }
    }

    @Test
    void mevcutHibernateVeritabaniVeriKaybetmedenBaselineAlinir() throws Exception {
        String url = yeniDbUrl();
        try (Connection c = DriverManager.getConnection(url, "sa", "")) {
            hibernateSemasiniKur(c);
            try (Statement s = c.createStatement()) {
                s.execute("INSERT INTO etkinlik_duyurular (baslik, tur, tarih) VALUES ('Eski etkinlik 1', 'Etkinlik', DATE '2026-01-10')");
                s.execute("INSERT INTO etkinlik_duyurular (baslik, tur) VALUES ('Eski etkinlik 2', 'Duyuru')");
                s.execute("INSERT INTO iletisim_mesajlari (ad_soyad, email, mesaj) VALUES ('Eski', 'e@example.com', 'Eski mesaj')");
                s.execute("INSERT INTO etkinlik_fotograflari (baslik, dosya_adi, resim_url) VALUES ('Foto', 'a.jpg', '/uploads/a.jpg')");
            }
        }

        try (ConfigurableApplicationContext ctx = uygulamayiAc(url);
             Connection c = DriverManager.getConnection(url, "sa", "")) {
            // V1 çalıştırılmadı (tablolar zaten vardı), yalnızca baseline kaydı düştü
            assertThat(gecmis(c)).containsExactly("1/BASELINE/true");
            assertThat(sayi(c, "etkinlik_duyurular")).isEqualTo(2);
            assertThat(sayi(c, "iletisim_mesajlari")).isEqualTo(1);
            assertThat(sayi(c, "etkinlik_fotograflari")).isEqualTo(1);

            // Kimlik (identity) sayacı kaldığı yerden devam eder; yeni kayıt eskileriyle çakışmaz
            EtkinlikDuyuruRepository repo = ctx.getBean(EtkinlikDuyuruRepository.class);
            EtkinlikDuyuru yeni = new EtkinlikDuyuru();
            yeni.setBaslik("Geçişten sonra");
            assertThat(repo.save(yeni).getId()).isEqualTo(3L);
            assertThat(repo.findAll()).extracting(EtkinlikDuyuru::getBaslik)
                    .containsExactlyInAnyOrder("Eski etkinlik 1", "Eski etkinlik 2", "Geçişten sonra");
        }

        // İkinci açılışta hiçbir şey yeniden çalışmaz
        try (ConfigurableApplicationContext ctx = uygulamayiAc(url);
             Connection c = DriverManager.getConnection(url, "sa", "")) {
            assertThat(gecmis(c)).containsExactly("1/BASELINE/true");
            assertThat(sayi(c, "etkinlik_duyurular")).isEqualTo(3);
        }
    }

    @Test
    void semaEntitylerleUyusmazsaUygulamaAcilmaz() throws Exception {
        String url = yeniDbUrl();
        try (Connection c = DriverManager.getConnection(url, "sa", "")) {
            hibernateSemasiniKur(c);
            try (Statement s = c.createStatement()) {
                s.execute("ALTER TABLE etkinlik_duyurular DROP COLUMN konum");
            }
        }
        // ddl-auto=update olsaydı Hibernate sütunu sessizce geri eklerdi; validate açılışı durdurur
        assertThatThrownBy(() -> uygulamayiAc(url).close())
                .rootCause()
                .hasMessageContaining("konum");
    }
}
