package tr.edu.ohu.tgk.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import jakarta.validation.Valid;
import tr.edu.ohu.tgk.dto.GaleriFotoIstegi;
import tr.edu.ohu.tgk.model.EtkinlikFotografi;
import tr.edu.ohu.tgk.repository.EtkinlikFotografiRepository;
import tr.edu.ohu.tgk.service.GorselDepolama;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/galeri")
@RequiredArgsConstructor
public class GaleriController {

    private final EtkinlikFotografiRepository galeriRepository;
    private final GorselDepolama gorselDepolama;

    @GetMapping
    public List<EtkinlikFotografi> fotograflariGetir(@RequestParam(required = false) String kategori) {
        if (kategori != null && !kategori.isBlank() && !kategori.equalsIgnoreCase("Tümü")) {
            return galeriRepository.findByKategoriIgnoreCase(kategori);
        }
        return galeriRepository.findAll();
    }

    @PostMapping("/yukle")
    public ResponseEntity<EtkinlikFotografi> fotografYukle(
            @Valid @ModelAttribute GaleriFotoIstegi istek,
            @RequestParam(value = "dosya", required = false) MultipartFile dosya
    ) throws IOException {
        // Metin alanları burada zaten doğrulanmış durumda; dosya ancak bundan sonra diske yazılır.
        // Tür dosya içeriğinden doğrulanır, uzantıyı sunucu belirler (bkz. GorselDepolama)
        String benzersizAd = gorselDepolama.kaydet(dosya, "galeri");
        try {
            return ResponseEntity.ok(galeriRepository.save(istek.entityOlustur(benzersizAd)));
        } catch (RuntimeException e) {
            gorselDepolama.sil(benzersizAd); // kayıt oluşmadıysa dosya sahipsiz kalmasın
            throw e;
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> sil(@PathVariable Long id) {
        galeriRepository.findById(id).ifPresent(foto -> {
            gorselDepolama.sil(foto.getDosyaAdi());
            galeriRepository.deleteById(id);
        });
        return ResponseEntity.noContent().build();
    }
}
