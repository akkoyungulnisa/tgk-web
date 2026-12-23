package tr.edu.ohu.tgk.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import tr.edu.ohu.tgk.model.IletisimMesaji;

/**
 * Herkese açık iletişim formu isteği. id ve gönderim tarihi istemciden alınmaz.
 */
public record IletisimIstegi(
        @NotBlank(message = "Ad soyad zorunludur.")
        @Size(max = 255, message = "Ad soyad en fazla 255 karakter olabilir.")
        String adSoyad,

        @NotBlank(message = "E-posta zorunludur.")
        @Email(message = "Geçerli bir e-posta adresi girin.")
        @Size(max = 255, message = "E-posta en fazla 255 karakter olabilir.")
        String email,

        @Size(max = 255, message = "Konu en fazla 255 karakter olabilir.")
        String konu,

        @NotBlank(message = "Mesaj zorunludur.")
        @Size(max = 2000, message = "Mesaj en fazla 2000 karakter olabilir.")
        String mesaj
) {
    public IletisimMesaji entityOlustur(LocalDateTime gonderimTarihi) {
        IletisimMesaji m = new IletisimMesaji();
        m.setAdSoyad(Metin.temizle(adSoyad));
        m.setEmail(Metin.temizle(email));
        m.setKonu(Metin.temizle(konu));
        m.setMesaj(Metin.temizle(mesaj));
        m.setGonderimTarihi(gonderimTarihi);
        return m;
    }
}
