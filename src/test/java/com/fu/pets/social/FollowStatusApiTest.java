package com.fu.pets.social;

import com.fu.pets.social.identity.application.port.in.TokenService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end coverage for the follow-status read endpoint
 * {@code GET /api/pets/{id}/follow-status?petId={currentPet}} via MockMvc + H2 test profile: NONE /
 * PENDING / FOLLOWING / REJECTED for the current pet toward the target pet, and the ownership /
 * existence failure branches (10002 / 10003).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FollowStatusApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private static final long ALICE_ID = 7002L;
    private static final long BOB_ID = 7003L;

    private String aliceToken;
    private String bobToken;

    @BeforeEach
    void setUp() {
        cleanup();
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status) "
                + "VALUES (?, 'status-follower', 'x', 'Alice', 'ENABLED')", ALICE_ID);
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status) "
                + "VALUES (?, 'status-target', 'x', 'Bob', 'ENABLED')", BOB_ID);
        aliceToken = tokenService.issueAccessToken(ALICE_ID, "status-follower");
        bobToken = tokenService.issueAccessToken(BOB_ID, "status-target");
    }

    @AfterEach
    void cleanup() {
        jdbcTemplate.update("DELETE FROM follow WHERE follower_pet_id IN "
                        + "(SELECT id FROM pet WHERE owner_id IN (?, ?)) "
                        + "OR following_pet_id IN (SELECT id FROM pet WHERE owner_id IN (?, ?))",
                ALICE_ID, BOB_ID, ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM block WHERE blocker_id IN (?, ?) OR target_account_id IN (?, ?)",
                ALICE_ID, BOB_ID, ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM notification WHERE recipient_id IN (?, ?)", ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM pet WHERE owner_id IN (?, ?)", ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM refresh_token WHERE user_id IN (?, ?)", ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM user_role WHERE user_id IN (?, ?)", ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM user_account WHERE id IN (?, ?)", ALICE_ID, BOB_ID);
    }

    // F1 / AC2 — no relationship reports NONE
    @Test
    void noRelationshipReturnsNone() throws Exception {
        Long alicePet = createPet(aliceToken, "旺财", false);
        Long bobPet = createPet(bobToken, "小咪", false);

        mockMvc.perform(get("/api/pets/" + bobPet + "/follow-status")
                        .param("petId", String.valueOf(alicePet))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("NONE"));
    }

    // F1 / AC2 — direct follow reports FOLLOWING
    @Test
    void directFollowReturnsFollowing() throws Exception {
        Long alicePet = createPet(aliceToken, "旺财", false);
        Long bobPet = createPet(bobToken, "小咪", false);
        follow(aliceToken, alicePet, bobPet);

        mockMvc.perform(get("/api/pets/" + bobPet + "/follow-status")
                        .param("petId", String.valueOf(alicePet))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("FOLLOWING"));
    }

    // F1 / AC2 — approval-gated follow reports PENDING
    @Test
    void approvalFollowReturnsPending() throws Exception {
        Long alicePet = createPet(aliceToken, "旺财", false);
        Long bobPet = createPet(bobToken, "小咪", true);
        follow(aliceToken, alicePet, bobPet);

        mockMvc.perform(get("/api/pets/" + bobPet + "/follow-status")
                        .param("petId", String.valueOf(alicePet))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("PENDING"));
    }

    // F1 / AC2 — rejected request reports REJECTED
    @Test
    void rejectedRequestReturnsRejected() throws Exception {
        Long alicePet = createPet(aliceToken, "旺财", false);
        Long bobPet = createPet(bobToken, "小咪", true);
        Long requestId = follow(aliceToken, alicePet, bobPet);

        mockMvc.perform(post("/api/follow-requests/" + requestId + "/reject")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        mockMvc.perform(get("/api/pets/" + bobPet + "/follow-status")
                        .param("petId", String.valueOf(alicePet))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("REJECTED"));
    }

    // F2 / AC2 failure branch — acting pet is not owned by the caller
    @Test
    void foreignPetReturnsForbidden() throws Exception {
        Long alicePet = createPet(aliceToken, "旺财", false);
        Long bobPet = createPet(bobToken, "小咪", false);

        mockMvc.perform(get("/api/pets/" + bobPet + "/follow-status")
                        .param("petId", String.valueOf(bobPet))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(10002));
    }

    // F2 / AC2 failure branch — acting pet does not exist
    @Test
    void missingPetReturnsNotFound() throws Exception {
        Long bobPet = createPet(bobToken, "小咪", false);

        mockMvc.perform(get("/api/pets/" + bobPet + "/follow-status")
                        .param("petId", "999999")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10003));
    }

    private Long follow(String token, Long followerPetId, Long targetPetId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/pets/" + targetPetId + "/follow")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", followerPetId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return readId(result);
    }

    private Long createPet(String token, String nickname, boolean followRequiresApproval) throws Exception {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("species", "DOG");
        fields.put("nickname", nickname);
        fields.put("avatarUrl", "/uploads/202612/a.png");
        fields.put("followRequiresApproval", followRequiresApproval);
        MvcResult result = mockMvc.perform(post("/api/pets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(fields)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return readId(result);
    }

    private Long readId(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.<Number>read(body, "$.data.id").longValue();
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
