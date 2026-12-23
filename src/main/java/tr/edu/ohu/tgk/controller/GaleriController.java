package tr.edu.ohu.tgk.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tr.edu.ohu.tgk.model.EtkinlikFotografi;
import tr.edu.ohu.tgk.repository.EtkinlikFotografiRepository;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/galeri")
@RequiredArgsConstructor
public class GaleriController {

    private final EtkinlikFotografiRepository galeriRepository;

    @Value("${app.upload.dir}")
    private String uploadDir;

    @GetMapping
    public List<EtkinlikFotografi> fotograflariGetir(@RequestParam(required = false) String kategori) {
        if (kategori != null && !kategori.isBlank() && !kategori.equalsIgnoreCase("Tümü")) {
            return galeriRepository.findByKategoriIgnoreCase(kategori);
        }
        return galeriRepository.findAll();
    }

    @PostMapping("/yukle")
    public ResponseEntity<?> fotografYukle(
            @RequestParam("dosya") MultipartFile dosya,
            @RequestParam("baslik") String baslik,
            @RequestParam("kategori") String kategori,
            @RequestParam("tarih") String tarihStr
    ) throws IOException {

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
        String benzersizAd = UUID.randomUUID() + uzanti;

        Path hedefYol = yuklemeKlasoru.resolve(benzersizAd);
        Files.copy(dosya.getInputStream(), hedefYol, StandardCopyOption.REPLACE_EXISTING);

        EtkinlikFotografi foto = new EtkinlikFotografi();
        foto.setBaslik(baslik);
        foto.setKategori(kategori);
        foto.setTarih(LocalDate.parse(tarihStr));
        foto.setDosyaAdi(benzersizAd);
        foto.setResimUrl("/uploads/" + benzersizAd);

        return ResponseEntity.ok(galeriRepository.save(foto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> sil(@PathVariable Long id) {
        galeriRepository.findById(id).ifPresent(foto -> {
            try {
                Path dosyaYolu = Paths.get(uploadDir).resolve(foto.getDosyaAdi());
                Files.deleteIfExists(dosyaYolu);
            } catch (IOException ignored) {
            }
            galeriRepository.deleteById(id);
        });
        return ResponseEntity.noContent().build();
    }
}
