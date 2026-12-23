package tr.edu.ohu.tgk.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import tr.edu.ohu.tgk.dto.IletisimIstegi;
import tr.edu.ohu.tgk.model.IletisimMesaji;
import tr.edu.ohu.tgk.repository.IletisimMesajiRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/iletisim")
@RequiredArgsConstructor
public class IletisimController {

    private final IletisimMesajiRepository repository;

    @GetMapping
    public List<IletisimMesaji> tumunuGetir() {
        return repository.findAllByOrderByGonderimTarihiDesc();
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> gonder(@Valid @RequestBody IletisimIstegi istek) {
        // id ve gönderim tarihi istemciden alınmaz; herkese açık uç kaydedilen veriyi geri döndürmez
        repository.save(istek.entityOlustur(LocalDateTime.now()));
        return ResponseEntity.ok(Map.of("durum", "alindi"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> sil(@PathVariable Long id) {
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
