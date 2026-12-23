package tr.edu.ohu.tgk.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tr.edu.ohu.tgk.model.EtkinlikFotografi;
import java.util.List;

public interface EtkinlikFotografiRepository extends JpaRepository<EtkinlikFotografi, Long> {
    List<EtkinlikFotografi> findByKategoriIgnoreCase(String kategori);
}
