package tr.edu.ohu.tgk.config;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Doğrulama hatalarını 400 ve düz metin Türkçe mesajla döndürür.
 * Yönetim paneli bu metni kullanıcıya olduğu gibi gösterir (bkz. app.js hataMesaji).
 */
@RestControllerAdvice
public class DogrulamaHataYonetimi {

    /** Biçimi hatalı (ör. tarih) alanlar için kullanıcıya gösterilecek adlar */
    private static final Map<String, String> ALAN_ADLARI = Map.of(
            "tarih", "Tarih");

    private static ResponseEntity<String> hata(String mesaj) {
        return ResponseEntity.badRequest()
                .contentType(new MediaType(MediaType.TEXT_PLAIN, java.nio.charset.StandardCharsets.UTF_8))
                .body(mesaj);
    }

    /** @Valid @RequestBody (MethodArgumentNotValidException) ve @Valid @ModelAttribute hataları */
    @ExceptionHandler(BindException.class)
    public ResponseEntity<String> dogrulamaHatasi(BindException e) {
        Set<String> mesajlar = new LinkedHashSet<>();
        for (FieldError alan : e.getFieldErrors()) {
            if (alan.isBindingFailure()) {
                mesajlar.add(ALAN_ADLARI.getOrDefault(alan.getField(), alan.getField()) + " geçersiz biçimde.");
            } else {
                mesajlar.add(alan.getDefaultMessage());
            }
        }
        if (mesajlar.isEmpty()) {
            mesajlar.add("Gönderilen bilgiler geçersiz.");
        }
        return hata(String.join(" ", mesajlar));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<String> okunamayanIstek(HttpMessageNotReadableException e) {
        return hata("Gönderilen veri okunamadı. Alanları (ör. tarih biçimini) kontrol edip tekrar deneyin.");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<String> gecersizParametre(MethodArgumentTypeMismatchException e) {
        return hata("Geçersiz değer: " + e.getName() + ".");
    }
}
