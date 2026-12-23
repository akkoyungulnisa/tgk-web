package tr.edu.ohu.tgk.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Yüklenen görselleri doğrulayıp kaydeder.
 * Dosya türü istemcinin bildirdiği Content-Type'a veya dosya adına göre değil,
 * dosyanın ilk baytlarına (imza) göre belirlenir; uzantı da buna göre sunucu tarafından verilir.
 */
@Service
public class GorselDepolama {

    public enum GorselTuru {
        JPEG(".jpg"), PNG(".png"), GIF(".gif"), WEBP(".webp");

        private final String uzanti;

        GorselTuru(String uzanti) {
            this.uzanti = uzanti;
        }

        public String uzanti() {
            return uzanti;
        }
    }

    /**
     * /uploads altından sunulmasına izin verilen uzantılar. ".jpeg", bu düzeltmeden önce
     * istemcinin verdiği uzantıyla kaydedilmiş eski görseller için listede.
     */
    public static final Set<String> SUNULABILIR_UZANTILAR = Set.of(".jpg", ".jpeg", ".png", ".gif", ".webp");

    private final Path klasor;

    public GorselDepolama(@Value("${app.upload.dir}") String uploadDir) {
        this.klasor = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    /** Dosya imzasından görsel türünü tespit eder; desteklenmeyen türlerde boş döner. */
    public static Optional<GorselTuru> turuTespitEt(byte[] b) {
        if (b == null) return Optional.empty();
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return Optional.of(GorselTuru.JPEG);
        }
        if (b.length >= 8 && Arrays.equals(Arrays.copyOf(b, 8),
                new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'})) {
            return Optional.of(GorselTuru.PNG);
        }
        if (b.length >= 6 && b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8'
                && (b[4] == '7' || b[4] == '9') && b[5] == 'a') {
            return Optional.of(GorselTuru.GIF);
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return Optional.of(GorselTuru.WEBP);
        }
        return Optional.empty();
    }

    /**
     * Görseli doğrular ve kaydeder.
     *
     * @param onEk dosya adı ön eki (ör. "galeri", "ekip"); yalnızca küçük harf
     * @return kaydedilen dosyanın adı (ör. "galeri-<uuid>.png")
     */
    public String kaydet(MultipartFile dosya, String onEk) throws IOException {
        if (dosya == null || dosya.isEmpty()) {
            throw new GecersizGorselException("Dosya seçilmedi veya dosya boş.");
        }
        byte[] icerik = dosya.getBytes();
        GorselTuru tur = turuTespitEt(icerik).orElseThrow(() -> new GecersizGorselException(
                "Desteklenmeyen dosya. Yalnızca JPEG, PNG, GIF veya WebP görseller yüklenebilir."));

        Files.createDirectories(klasor);
        String ad = onEk + "-" + UUID.randomUUID() + tur.uzanti();
        Path hedef = klasor.resolve(ad);

        // Önce geçici dosyaya yaz, sonra taşı: yarım kalmış dosya yayınlanmasın
        Path gecici = Files.createTempFile(klasor, ".yukleme-", ".tmp");
        try {
            Files.write(gecici, icerik);
            Files.move(gecici, hedef, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(gecici);
        }
        return ad;
    }

    /** Kayıtlı bir görseli siler. Klasör dışına çıkan veya beklenmeyen adları yok sayar. */
    public void sil(String dosyaAdi) {
        if (dosyaAdi == null) return;
        Path yol = klasor.resolve(dosyaAdi).normalize();
        if (!yol.getParent().equals(klasor)) return;
        try {
            Files.deleteIfExists(yol);
        } catch (IOException ignored) {
            // dosya silinemese de kayıt silinebilir
        }
    }

    public static class GecersizGorselException extends RuntimeException {
        public GecersizGorselException(String mesaj) {
            super(mesaj);
        }
    }
}
