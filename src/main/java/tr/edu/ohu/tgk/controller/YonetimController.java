package tr.edu.ohu.tgk.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import jakarta.validation.Valid;
import tr.edu.ohu.tgk.dto.EkipUyesiIstegi;
import tr.edu.ohu.tgk.model.YonetimUyesi;
import tr.edu.ohu.tgk.repository.YonetimUyesiRepository;
import tr.edu.ohu.tgk.service.GorselDepolama;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/ekip")
@RequiredArgsConstructor
public class YonetimController {

    private final YonetimUyesiRepository repository;
    private final GorselDepolama gorselDepolama;

    @GetMapping
    public List<YonetimUyesi> tumunuGetir() {
        return repository.findAll();
    }

    @PostMapping
    public ResponseEntity<YonetimUyesi> ekle(
            @Valid @ModelAttribute EkipUyesiIstegi istek,
            @RequestParam(value = "dosya", required = false) MultipartFile dosya
    ) throws IOException {
        YonetimUyesi uye = istek.entityOlustur();

        if (dosya != null && !dosya.isEmpty()) {
            String benzersizAd = gorselDepolama.kaydet(dosya, "ekip");
            uye.setDosyaAdi(benzersizAd);
            uye.setFotoUrl("/uploads/" + benzersizAd);
        }

        try {
            return ResponseEntity.ok(repository.save(uye));
        } catch (RuntimeException e) {
            gorselDepolama.sil(uye.getDosyaAdi());
            throw e;
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> sil(@PathVariable Long id) {
        repository.findById(id).ifPresent(uye -> {
            gorselDepolama.sil(uye.getDosyaAdi());
            repository.deleteById(id);
        });
        return ResponseEntity.noContent().build();
    }
}
