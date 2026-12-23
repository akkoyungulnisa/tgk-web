package tr.edu.ohu.tgk.dto;

/** İstek metinlerini kaydetmeden önce düzenler. */
public final class Metin {

    /** http(s) bağlantısı ya da boş değer */
    public static final String URL_DESENI = "(?i)^$|^https?://\\S+$";

    private Metin() {
    }

    /** Baştaki/sondaki boşlukları siler; boş kalan metni null yapar. */
    public static String temizle(String deger) {
        if (deger == null) return null;
        String kirpilmis = deger.strip();
        return kirpilmis.isEmpty() ? null : kirpilmis;
    }
}
