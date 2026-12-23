package tr.edu.ohu.tgk.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "yonetim_uyeleri")
@Data
public class YonetimUyesi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String adSoyad;

    @Column(nullable = false)
    private String gorev;

    private String bolum;
    private String sosyalLink;
    private String dosyaAdi;
    private String fotoUrl;
}
