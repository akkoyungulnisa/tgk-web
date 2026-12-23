package tr.edu.ohu.tgk.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tr.edu.ohu.tgk.model.EtkinlikDuyuru;
import java.util.List;

public interface EtkinlikDuyuruRepository extends JpaRepository<EtkinlikDuyuru, Long> {
    List<EtkinlikDuyuru> findAllByOrderByTarihAsc();
}
