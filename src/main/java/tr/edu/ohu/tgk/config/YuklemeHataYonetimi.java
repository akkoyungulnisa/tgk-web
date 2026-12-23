package tr.edu.ohu.tgk.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import tr.edu.ohu.tgk.service.GorselDepolama.GecersizGorselException;

/** Dosya yükleme hatalarını 500 yerine anlaşılır 4xx yanıtlara çevirir. */
@RestControllerAdvice
public class YuklemeHataYonetimi {

    @Value("${spring.servlet.multipart.max-file-size:10MB}")
    private String azamiBoyut;

    @ExceptionHandler(GecersizGorselException.class)
    public ResponseEntity<String> gecersizGorsel(GecersizGorselException e) {
        return ResponseEntity.badRequest().body(e.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<String> cokBuyuk(MaxUploadSizeExceededException e) {
        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE)
                .body("Dosya çok büyük. En fazla " + azamiBoyut + " yüklenebilir.");
    }
}
