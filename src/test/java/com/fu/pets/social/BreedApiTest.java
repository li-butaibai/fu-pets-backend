package com.fu.pets.social;

import com.fu.pets.social.identity.application.port.in.TokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end coverage for the breed master-data endpoint via MockMvc + H2 test profile: the
 * species → breed query returns the seeded breeds with groupName/name/alias/popularity, the
 * no-parameter query returns all 162 rows, every one of the ten species has its seeded count, an
 * unknown species answers 10004, and the endpoint requires authentication.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BreedApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final long USER_ID = 7001L;

    private static final Map<String, Integer> SPECIES_COUNTS = Map.of(
            "DOG", 48, "CAT", 18, "BIRD", 21, "FISH", 25, "RABBIT", 8,
            "RODENT", 8, "TURTLE", 9, "REPTILE", 15, "AMPHIBIAN", 4, "EXOTIC", 6);

    private String token;

    @BeforeEach
    void setUp() {
        cleanup();
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status) "
                + "VALUES (?, 'breed-viewer', 'x', 'Breed', 'ENABLED')", USER_ID);
        token = tokenService.issueAccessToken(USER_ID, "breed-viewer");
    }

    @AfterEach
    void cleanup() {
        jdbcTemplate.update("DELETE FROM refresh_token WHERE user_id = ?", USER_ID);
        jdbcTemplate.update("DELETE FROM user_role WHERE user_id = ?", USER_ID);
        jdbcTemplate.update("DELETE FROM user_account WHERE id = ?", USER_ID);
    }

    @Test
    void listBreedsBySpeciesReturnsThatSpeciesBreeds() throws Exception {
        mockMvc.perform(get("/api/breeds").param("species", "DOG")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.length()").value(48))
                .andExpect(jsonPath("$.data[0].species").value("DOG"))
                .andExpect(jsonPath("$.data[0].groupName").isNotEmpty())
                .andExpect(jsonPath("$.data[0].name").isNotEmpty())
                .andExpect(jsonPath("$.data[0].alias").isNotEmpty())
                .andExpect(jsonPath("$.data[0].popularity").isNotEmpty());
    }

    @Test
    void listBreedsWithoutSpeciesReturnsAll() throws Exception {
        mockMvc.perform(get("/api/breeds")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.length()").value(162));
    }

    @Test
    void everySpeciesHasItsSeededBreedCount() throws Exception {
        for (Map.Entry<String, Integer> entry : SPECIES_COUNTS.entrySet()) {
            mockMvc.perform(get("/api/breeds").param("species", entry.getKey())
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.length()").value(entry.getValue()))
                    .andExpect(jsonPath("$.data[0].species").value(entry.getKey()));
        }
    }

    @Test
    void unknownSpeciesReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/breeds").param("species", "OTHER")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10004));
    }

    @Test
    void requiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/breeds"))
                .andExpect(status().isUnauthorized());
    }
}
