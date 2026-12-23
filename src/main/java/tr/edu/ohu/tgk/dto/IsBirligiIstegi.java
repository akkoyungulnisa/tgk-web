package tr.edu.ohu.tgk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import tr.edu.ohu.tgk.model.IsBirligi;

/** Yeni iş birliği isteği (multipart form alanları; logo ayrıca alınır). */
public record IsBirligiIstegi(
        @NotBlank(message = "Kurum adı zorunludur.")
        @Size(max = 255, message = "Kurum adı en fazla 255 karakter olabilir.")
        String kurumAdi,

        @Size(max = 255, message = "Tür en fazla 255 karakter olabilir.")
        String tur,

        @Size(max = 1000, message = "Açıklama en fazla 1000 karakter olabilir.")
        String aciklama
) {
    public IsBirligi entityOlustur() {
        IsBirligi i = new IsBirligi();
        i.setKurumAdi(Metin.temizle(kurumAdi));
        i.setTur(Metin.temizle(tur));
        i.setAciklama(Metin.temizle(aciklama));
        return i;
    }
}
