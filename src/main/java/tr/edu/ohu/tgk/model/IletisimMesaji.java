package tr.edu.ohu.tgk.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "iletisim_mesajlari")
@Data
public class IletisimMesaji {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String adSoyad;

    @Column(nullable = false)
    private String email;

    private String konu;

    @Column(nullable = false, length = 2000)
    private String mesaj;

    private LocalDateTime gonderimTarihi;
}
