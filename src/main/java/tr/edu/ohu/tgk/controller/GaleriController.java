package tr.edu.ohu.tgk.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tr.edu.ohu.tgk.model.EtkinlikFotografi;
import tr.edu.ohu.tgk.repository.EtkinlikFotografiRepository;
import tr.edu.ohu.tgk.service.GorselDepolama;

import java.io.IOException;
import java.time.LocalDate;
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
    public ResponseEntity<?> fotografYukle(
            @RequestParam("dosya") MultipartFile dosya,
            @RequestParam("baslik") String baslik,
            @RequestParam("kategori") String kategori,
            @RequestParam("tarih") String tarihStr
    ) throws IOException {

        // Tür dosya içeriğinden doğrulanır, uzantıyı sunucu belirler (bkz. GorselDepolama)
        String benzersizAd = gorselDepolama.kaydet(dosya, "galeri");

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
            gorselDepolama.sil(foto.getDosyaAdi());
            galeriRepository.deleteById(id);
        });
        return ResponseEntity.noContent().build();
    }
}
