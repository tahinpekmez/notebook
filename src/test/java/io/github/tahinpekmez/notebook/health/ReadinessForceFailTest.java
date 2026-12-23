package io.github.tahinpekmez.notebook.health;

import static org.mockito.BDDMockito.willReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Connection;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "spring.flyway.enabled=false",
        "management.endpoint.health.group.readiness.show-components=always",
        "READINESS_FORCE_FAIL=true"
})
@AutoConfigureMockMvc
@Import(MockDataSourceConfiguration.class)
class ReadinessForceFailTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DataSource dataSource;

    @Test
    void staysAliveButNotReadyEvenWhenDatabaseIsUp() throws Exception {
        Connection connection = MockDataSourceConfiguration.healthyConnection();
        willReturn(connection).given(dataSource).getConnection();

        mockMvc.perform(get("/actuator/health/readiness"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.components.db.status").value("UP"))
                .andExpect(jsonPath("$.components.readinessSwitch.status").value("DOWN"));
        mockMvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
    }
}
