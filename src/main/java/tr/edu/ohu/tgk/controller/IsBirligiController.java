package tr.edu.ohu.tgk.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import jakarta.validation.Valid;
import tr.edu.ohu.tgk.dto.IsBirligiIstegi;
import tr.edu.ohu.tgk.model.IsBirligi;
import tr.edu.ohu.tgk.repository.IsBirligiRepository;
import tr.edu.ohu.tgk.service.GorselDepolama;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/is-birlikleri")
@RequiredArgsConstructor
public class IsBirligiController {

    private final IsBirligiRepository isBirligiRepository;
    private final GorselDepolama gorselDepolama;

    @GetMapping
    public List<IsBirligi> tumunuGetir() {
        return isBirligiRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<IsBirligi> ekle(
            @Valid @ModelAttribute IsBirligiIstegi istek,
            @RequestParam(value = "dosya", required = false) MultipartFile dosya
    ) throws IOException {
        IsBirligi isBirligi = istek.entityOlustur();

        if (dosya != null && !dosya.isEmpty()) {
            String benzersizAd = gorselDepolama.kaydet(dosya, "isbirligi");
            isBirligi.setDosyaAdi(benzersizAd);
            isBirligi.setLogoUrl("/uploads/" + benzersizAd);
        }

        try {
            return ResponseEntity.ok(isBirligiRepository.save(isBirligi));
        } catch (RuntimeException e) {
            gorselDepolama.sil(isBirligi.getDosyaAdi());
            throw e;
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> sil(@PathVariable Long id) {
        isBirligiRepository.findById(id).ifPresent(item -> {
            gorselDepolama.sil(item.getDosyaAdi());
            isBirligiRepository.deleteById(id);
        });
        return ResponseEntity.noContent().build();
    }
}
