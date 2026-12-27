package edu.ev.station;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:station;MODE=PostgreSQL",
    "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureMockMvc
class ApiTest {
    @DynamicPropertySource static void keys(DynamicPropertyRegistry env) {
        env.add("app.jwt",()->UUID.randomUUID().toString());
        env.add("app.internal",()->UUID.randomUUID().toString());
    }
    @Autowired MockMvc api;
    @Autowired Drivers drivers;
    @Test void readsSeededPointFromDatabase() throws Exception {
        api.perform(get("/api/stations/101")).andExpect(status().isOk())
            .andExpect(jsonPath("$.station").value("Moda Pier"));
        api.perform(get("/api/stations/9999")).andExpect(status().isNotFound());
    }
    @Test void registrationValidatesAndHashes() throws Exception {
        api.perform(post("/api/auth/register").contentType("application/json").content("{}"))
            .andExpect(status().isBadRequest());
        String password=UUID.randomUUID().toString();
        String body="""
            {"email":"test@example.test","password":"%s"}
            """.formatted(password);
        api.perform(post("/api/auth/register").contentType("application/json").content(body))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.token").isNotEmpty());
        var d=drivers.findByEmail("test@example.test").orElseThrow();
        assertNotEquals(password,d.passwordHash);
        api.perform(post("/api/auth/register").contentType("application/json").content(body))
            .andExpect(status().isConflict());
    }
}
