package tr.edu.ohu.tgk.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.format.annotation.DateTimeFormat;

import tr.edu.ohu.tgk.model.EtkinlikFotografi;

/** Galeri fotoğrafı isteği (multipart form alanları; görsel ayrıca alınır). */
public record GaleriFotoIstegi(
        @NotBlank(message = "Fotoğraf başlığı zorunludur.")
        @Size(max = 255, message = "Fotoğraf başlığı en fazla 255 karakter olabilir.")
        String baslik,

        @NotBlank(message = "Kategori zorunludur.")
        @Size(max = 255, message = "Kategori en fazla 255 karakter olabilir.")
        String kategori,

        @NotNull(message = "Tarih zorunludur.")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate tarih
) {
    public EtkinlikFotografi entityOlustur(String dosyaAdi) {
        EtkinlikFotografi f = new EtkinlikFotografi();
        f.setBaslik(Metin.temizle(baslik));
        f.setKategori(Metin.temizle(kategori));
        f.setTarih(tarih);
        f.setDosyaAdi(dosyaAdi);
        f.setResimUrl("/uploads/" + dosyaAdi);
        return f;
    }
}
