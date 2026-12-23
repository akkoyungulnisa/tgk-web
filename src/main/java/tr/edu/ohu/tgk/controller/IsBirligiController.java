package tr.edu.ohu.tgk.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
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
            String benzersizAd = gorselDepolama.kaydet(dosya, "isbirligi");
            isBirligi.setDosyaAdi(benzersizAd);
            isBirligi.setLogoUrl("/uploads/" + benzersizAd);
        }

        return ResponseEntity.ok(isBirligiRepository.save(isBirligi));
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
