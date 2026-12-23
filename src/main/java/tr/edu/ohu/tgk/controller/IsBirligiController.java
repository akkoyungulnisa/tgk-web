package tr.edu.ohu.tgk.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tr.edu.ohu.tgk.model.IsBirligi;
import tr.edu.ohu.tgk.repository.IsBirligiRepository;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/is-birlikleri")
@RequiredArgsConstructor
public class IsBirligiController {

    private final IsBirligiRepository isBirligiRepository;

    @Value("${app.upload.dir}")
    private String uploadDir;

    @GetMapping
    public List<IsBirligi> tumunuGetir() {
        return isBirligiRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<?> ekle(
            @RequestParam("kurumAdi") String kurumAdi,
            @RequestParam(value = "tur", required = false) String tur,
            @RequestParam(value = "aciklama", required = false) String aciklama,
            @RequestParam(value = "dosya", required = false) MultipartFile dosya
    ) throws IOException {

        IsBirligi isBirligi = new IsBirligi();
        isBirligi.setKurumAdi(kurumAdi);
        isBirligi.setTur(tur);
        isBirligi.setAciklama(aciklama);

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
                    : ".png";
            String benzersizAd = "isbirligi-" + UUID.randomUUID() + uzanti;

            Files.copy(dosya.getInputStream(), yuklemeKlasoru.resolve(benzersizAd), StandardCopyOption.REPLACE_EXISTING);
            isBirligi.setDosyaAdi(benzersizAd);
            isBirligi.setLogoUrl("/uploads/" + benzersizAd);
        }

        return ResponseEntity.ok(isBirligiRepository.save(isBirligi));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> sil(@PathVariable Long id) {
        isBirligiRepository.findById(id).ifPresent(item -> {
            if (item.getDosyaAdi() != null) {
                try {
                    Files.deleteIfExists(Paths.get(uploadDir).resolve(item.getDosyaAdi()));
                } catch (IOException ignored) {
                }
            }
            isBirligiRepository.deleteById(id);
        });
        return ResponseEntity.noContent().build();
    }
}
