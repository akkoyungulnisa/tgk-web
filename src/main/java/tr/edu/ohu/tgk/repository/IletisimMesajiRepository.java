package tr.edu.ohu.tgk.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tr.edu.ohu.tgk.model.IletisimMesaji;
import java.util.List;

public interface IletisimMesajiRepository extends JpaRepository<IletisimMesaji, Long> {
    List<IletisimMesaji> findAllByOrderByGonderimTarihiDesc();
}
