package tr.edu.ohu.tgk.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import tr.edu.ohu.tgk.model.EtkinlikDuyuru;

/**
 * Yeni etkinlik/duyuru isteği. id içermez: istemci mevcut bir kaydın üzerine yazamaz.
 * Sınırlar veritabanı sütunlarıyla aynıdır (bkz. V1__ilk_sema.sql).
 */
public record EtkinlikIstegi(
        @NotBlank(message = "Başlık zorunludur.")
        @Size(max = 255, message = "Başlık en fazla 255 karakter olabilir.")
        String baslik,

        @NotBlank(message = "Tür zorunludur.")
        @Pattern(regexp = "^(Etkinlik|Duyuru)$", message = "Tür 'Etkinlik' veya 'Duyuru' olmalıdır.")
        String tur,

        @NotNull(message = "Tarih zorunludur.")
        LocalDate tarih,

        @Size(max = 255, message = "Saat en fazla 255 karakter olabilir.")
        String saat,

        @Size(max = 255, message = "Konum en fazla 255 karakter olabilir.")
        String konum,

        @Size(max = 1000, message = "Açıklama en fazla 1000 karakter olabilir.")
        String aciklama,

        @Size(max = 255, message = "Başvuru linki en fazla 255 karakter olabilir.")
        @Pattern(regexp = Metin.URL_DESENI, message = "Başvuru linki http:// veya https:// ile başlamalıdır.")
        String basvuruLinki
) {
    public EtkinlikDuyuru entityOlustur() {
        EtkinlikDuyuru e = new EtkinlikDuyuru();
        e.setBaslik(Metin.temizle(baslik));
        e.setTur(tur);
        e.setTarih(tarih);
        e.setSaat(Metin.temizle(saat));
        e.setKonum(Metin.temizle(konum));
        e.setAciklama(Metin.temizle(aciklama));
        e.setBasvuruLinki(Metin.temizle(basvuruLinki));
        return e;
    }
}
