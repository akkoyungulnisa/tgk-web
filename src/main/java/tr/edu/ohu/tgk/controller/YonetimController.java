package tr.edu.ohu.tgk.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tr.edu.ohu.tgk.model.YonetimUyesi;
import tr.edu.ohu.tgk.repository.YonetimUyesiRepository;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/ekip")
@RequiredArgsConstructor
public class YonetimController {

    private final YonetimUyesiRepository repository;

    @Value("${app.upload.dir}")
    private String uploadDir;

    @GetMapping
    public List<YonetimUyesi> tumunuGetir() {
        return repository.findAll();
    }

    @PostMapping
    public ResponseEntity<?> ekle(
            @RequestParam("adSoyad") String adSoyad,
            @RequestParam("gorev") String gorev,
            @RequestParam(value = "bolum", required = false) String bolum,
            @RequestParam(value = "sosyalLink", required = false) String sosyalLink,
            @RequestParam(value = "dosya", required = false) MultipartFile dosya
    ) throws IOException {

        YonetimUyesi uye = new YonetimUyesi();
        uye.setAdSoyad(adSoyad);
        uye.setGorev(gorev);
        uye.setBolum(bolum);
        uye.setSosyalLink(sosyalLink);

        if (dosya != null && !dosya.isEmpty()) {
            String icerikTuru = dosya.getContentType();
            if (icerikTuru == null || !icerikTuru.startsWith("image/")) {
                return ResponseEntity.badRequest().body("Sadece resim dosyaları yüklenebilir.");
            }

            Path yuklemeKlasoru = Paths.get(uploadDir);
            if (!Files.exists(yuklemeKlasoru)) {
                Files.createDirectories(yuklemeKlasoru);
            }

            String orijinalAd = dosya.getOriginalFilename();
            String uzanti = (orijinalAd != null && orijinalAd.contains("."))
                    ? orijinalAd.substring(orijinalAd.lastIndexOf("."))
                    : ".jpg";
            String benzersizAd = "ekip-" + UUID.randomUUID() + uzanti;

            Files.copy(dosya.getInputStream(), yuklemeKlasoru.resolve(benzersizAd), StandardCopyOption.REPLACE_EXISTING);
            uye.setDosyaAdi(benzersizAd);
            uye.setFotoUrl("/uploads/" + benzersizAd);
        }

        return ResponseEntity.ok(repository.save(uye));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> sil(@PathVariable Long id) {
        repository.findById(id).ifPresent(uye -> {
            if (uye.getDosyaAdi() != null) {
                try {
                    Files.deleteIfExists(Paths.get(uploadDir).resolve(uye.getDosyaAdi()));
                } catch (IOException ignored) {
                }
            }
            repository.deleteById(id);
        });
        return ResponseEntity.noContent().build();
    }
}
