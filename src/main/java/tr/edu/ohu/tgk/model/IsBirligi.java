package tr.edu.ohu.tgk.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "is_birlikleri")
@Data
public class IsBirligi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String kurumAdi;

    private String tur;

    @Column(length = 1000)
    private String aciklama;

    private String dosyaAdi;
    private String logoUrl;
}
