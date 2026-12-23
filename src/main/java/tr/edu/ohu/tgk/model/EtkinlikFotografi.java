package tr.edu.ohu.tgk.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;

@Entity
@Table(name = "etkinlik_fotograflari")
@Data
public class EtkinlikFotografi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String baslik;

    private String kategori;
    private LocalDate tarih;

    @Column(nullable = false)
    private String dosyaAdi;

    @Column(nullable = false)
    private String resimUrl;
}
