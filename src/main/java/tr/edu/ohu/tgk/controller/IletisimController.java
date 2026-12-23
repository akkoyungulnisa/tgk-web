package tr.edu.ohu.tgk.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tr.edu.ohu.tgk.model.IletisimMesaji;
import tr.edu.ohu.tgk.repository.IletisimMesajiRepository;

import java.time.LocalDateTime;
import java.util.List;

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
    public ResponseEntity<IletisimMesaji> gonder(@RequestBody IletisimMesaji mesaj) {
        mesaj.setGonderimTarihi(LocalDateTime.now());
        return ResponseEntity.ok(repository.save(mesaj));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> sil(@PathVariable Long id) {
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
