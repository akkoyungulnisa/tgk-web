package tr.edu.ohu.tgk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import tr.edu.ohu.tgk.model.YonetimUyesi;

/** Yeni yönetim/ekip üyesi isteği (multipart form alanları; fotoğraf ayrıca alınır). */
public record EkipUyesiIstegi(
        @NotBlank(message = "Ad soyad zorunludur.")
        @Size(max = 255, message = "Ad soyad en fazla 255 karakter olabilir.")
        String adSoyad,

        @NotBlank(message = "Görev zorunludur.")
        @Size(max = 255, message = "Görev en fazla 255 karakter olabilir.")
        String gorev,

        @Size(max = 255, message = "Bölüm en fazla 255 karakter olabilir.")
        String bolum,

        @Size(max = 255, message = "Profil linki en fazla 255 karakter olabilir.")
        @Pattern(regexp = Metin.URL_DESENI, message = "Profil linki http:// veya https:// ile başlamalıdır.")
        String sosyalLink
) {
    public YonetimUyesi entityOlustur() {
        YonetimUyesi u = new YonetimUyesi();
        u.setAdSoyad(Metin.temizle(adSoyad));
        u.setGorev(Metin.temizle(gorev));
        u.setBolum(Metin.temizle(bolum));
        u.setSosyalLink(Metin.temizle(sosyalLink));
        return u;
    }
}
