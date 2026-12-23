package tr.edu.ohu.tgk.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;

@Entity
@Table(name = "etkinlik_duyurular")
@Data
public class EtkinlikDuyuru {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String baslik;

    private String tur; // Etkinlik veya Duyuru
    private LocalDate tarih;
    private String saat;
    private String konum;

    @Column(length = 1000)
    private String aciklama;

    private String basvuruLinki;
}
