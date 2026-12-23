package tr.edu.ohu.tgk;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"app.admin.password=Test-Yonetici-Sifresi-2026",
		// Testler repodaki gerçek ./data veritabanına dokunmasın
		"spring.datasource.url=jdbc:h2:mem:baglamtest;DB_CLOSE_DELAY=-1"
})
class TgkApplicationTests {

	@Test
	void contextLoads() {
	}

}
