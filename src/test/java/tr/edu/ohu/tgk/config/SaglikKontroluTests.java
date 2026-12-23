package tr.edu.ohu.tgk.config;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "app.admin.username=testadmin",
        "app.admin.password=Test-Yonetici-Sifresi-2026",
        "spring.datasource.url=jdbc:h2:mem:saglikTest;DB_CLOSE_DELAY=-1",
        "app.upload.dir=${java.io.tmpdir}/tgk-test-uploads"
})
@AutoConfigureMockMvc
class SaglikKontroluTests {

    @Autowired
    private MockMvc mvc;

    @Test
    void saglikKontroluOturumsuzErisilirVeUpDoner() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                // Bileşen ayrıntıları (veritabanı, disk yolu vb.) dışarıya gösterilmez
                .andExpect(jsonPath("$.components").doesNotExist());
    }

    @Test
    void canlilikVeHazirlikProblariErisilir() throws Exception {
        mvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health/readiness")).andExpect(status().isOk());
    }

    @Test
    void digerActuatorUclariKapali() throws Exception {
        // Açık izin listesinde olmayan her şey reddedilir: oturumsuz istek girişe yönlendirilir,
        // yönetici oturumuyla bile erişilemez
        mvc.perform(get("/actuator/env")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/actuator/env").with(user("testadmin").roles("ADMIN"))).andExpect(status().isForbidden());
        mvc.perform(get("/actuator").with(user("testadmin").roles("ADMIN"))).andExpect(status().isForbidden());
    }
}
