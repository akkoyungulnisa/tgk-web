package tr.edu.ohu.tgk.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import tr.edu.ohu.tgk.dto.EtkinlikIstegi;
import tr.edu.ohu.tgk.model.EtkinlikDuyuru;
import tr.edu.ohu.tgk.repository.EtkinlikDuyuruRepository;

import java.util.List;

@RestController
@RequestMapping("/api/etkinlikler")
@RequiredArgsConstructor
public class EtkinlikDuyuruController {

    private final EtkinlikDuyuruRepository repository;

    @GetMapping
    public List<EtkinlikDuyuru> tumunuGetir() {
        return repository.findAllByOrderByTarihAsc();
    }

    @PostMapping
    public ResponseEntity<EtkinlikDuyuru> ekle(@Valid @RequestBody EtkinlikIstegi istek) {
        // Entity istemciden alınmaz: gövdedeki "id" yok sayılır, mevcut kayıt ezilemez
        return ResponseEntity.ok(repository.save(istek.entityOlustur()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> sil(@PathVariable Long id) {
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
