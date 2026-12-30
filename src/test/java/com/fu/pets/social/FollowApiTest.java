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
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end coverage for the follow endpoints via MockMvc + H2 test profile: direct follow vs
 * approval-gated follow, approve / reject / unfollow, the following / followers lists keyed to the
 * current pet, the FOLLOWED / FOLLOW_REQUEST notifications and the blocked-interaction guard (40001).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FollowApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private static final long ALICE_ID = 5002L;
    private static final long BOB_ID = 5003L;

    private String aliceToken;
    private String bobToken;

    @BeforeEach
    void setUp() {
        cleanup();
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status) "
                + "VALUES (?, 'follow-follower', 'x', 'Alice', 'ENABLED')", ALICE_ID);
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status) "
                + "VALUES (?, 'follow-target', 'x', 'Bob', 'ENABLED')", BOB_ID);
        aliceToken = tokenService.issueAccessToken(ALICE_ID, "follow-follower");
        bobToken = tokenService.issueAccessToken(BOB_ID, "follow-target");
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

    // F5 / AC1 + AC6 — direct follow is immediate, notifies the target owner and feeds the following list
    @Test
    void followWithoutApprovalIsImmediateAndNotifies() throws Exception {
        Long alicePet = createPet(aliceToken, "旺财", false);
        Long bobPet = createPet(bobToken, "小咪", false);

        mockMvc.perform(post("/api/pets/" + bobPet + "/follow")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", alicePet))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("FOLLOWING"))
                .andExpect(jsonPath("$.data.followerPetId").value(alicePet))
                .andExpect(jsonPath("$.data.followingPetId").value(bobPet));

        assertThat(notificationTypes(bobToken)).contains("FOLLOWED");

        mockMvc.perform(get("/api/pets/" + alicePet + "/following")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data[0].id").value(bobPet));
    }

    // F6 / AC2 + AC6 — approval-gated follow goes PENDING, notifies FOLLOW_REQUEST, approve activates it
    @Test
    void followRequiringApprovalIsPendingThenApproved() throws Exception {
        Long alicePet = createPet(aliceToken, "旺财", false);
        Long bobPet = createPet(bobToken, "小咪", true);

        MvcResult result = mockMvc.perform(post("/api/pets/" + bobPet + "/follow")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", alicePet))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andReturn();

        Long requestId = readId(result);
        assertThat(notificationTypes(bobToken)).contains("FOLLOW_REQUEST");

        mockMvc.perform(post("/api/follow-requests/" + requestId + "/approve")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("FOLLOWING"));

        mockMvc.perform(get("/api/pets/" + alicePet + "/following")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(bobPet));
    }

    // F7 / AC2 — reject sets REJECTED
    @Test
    void rejectFollowRequestSetsRejected() throws Exception {
        Long alicePet = createPet(aliceToken, "旺财", false);
        Long bobPet = createPet(bobToken, "小咪", true);

        Long requestId = follow(aliceToken, alicePet, bobPet);

        mockMvc.perform(post("/api/follow-requests/" + requestId + "/reject")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("REJECTED"));

        mockMvc.perform(get("/api/pets/" + alicePet + "/following")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    // F8 / AC3 — unfollow removes the relationship
    @Test
    void unfollowRemovesRelationship() throws Exception {
        Long alicePet = createPet(aliceToken, "旺财", false);
        Long bobPet = createPet(bobToken, "小咪", false);
        follow(aliceToken, alicePet, bobPet);

        mockMvc.perform(delete("/api/pets/" + bobPet + "/follow")
                        .param("petId", String.valueOf(alicePet))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        mockMvc.perform(get("/api/pets/" + alicePet + "/following")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    // F9 / AC4 — following and followers lists are keyed to the given current pet
    @Test
    void followingAndFollowersLists() throws Exception {
        Long alicePet = createPet(aliceToken, "旺财", false);
        Long bobPet = createPet(bobToken, "小咪", false);
        follow(aliceToken, alicePet, bobPet);

        mockMvc.perform(get("/api/pets/" + alicePet + "/following")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data[0].id").value(bobPet))
                .andExpect(jsonPath("$.data[0].nickname").value("小咪"));

        mockMvc.perform(get("/api/pets/" + bobPet + "/followers")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data[0].id").value(alicePet))
                .andExpect(jsonPath("$.data[0].nickname").value("旺财"));
    }

    // F10 / AC5 — a follower blocked by the target owner is rejected with 40001
    @Test
    void blockedFollowerCannotFollow() throws Exception {
        Long alicePet = createPet(aliceToken, "旺财", false);
        Long bobPet = createPet(bobToken, "小咪", false);

        mockMvc.perform(post("/api/blocks")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("level", "PET", "targetPetId", alicePet))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        mockMvc.perform(post("/api/pets/" + bobPet + "/follow")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", alicePet))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40001));
    }

    // F11 — ownership, existence and state failure branches
    @Test
    void failureBranches() throws Exception {
        Long alicePet = createPet(aliceToken, "旺财", false);
        Long bobPet = createPet(bobToken, "小咪", true);
        Long pendingRequest = follow(aliceToken, alicePet, bobPet);

        // following as someone else's pet -> 10002
        mockMvc.perform(post("/api/pets/" + bobPet + "/follow")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", bobPet))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(10002));

        // missing target -> 10003
        mockMvc.perform(post("/api/pets/999999/follow")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", alicePet))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10003));

        // self-follow -> 10004
        mockMvc.perform(post("/api/pets/" + alicePet + "/follow")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", alicePet))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10004));

        // non-owner approve -> 10002
        mockMvc.perform(post("/api/follow-requests/" + pendingRequest + "/approve")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(10002));

        // the owner approves the PENDING request; a second approve on FOLLOWING is 10004
        mockMvc.perform(post("/api/follow-requests/" + pendingRequest + "/approve")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("FOLLOWING"));
        mockMvc.perform(post("/api/follow-requests/" + pendingRequest + "/approve")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10004));

        // rejecting a non-pending request -> 10004
        mockMvc.perform(post("/api/follow-requests/" + pendingRequest + "/reject")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10004));

        // unfollow, then a second unfollow on a missing relationship -> 10003
        mockMvc.perform(delete("/api/pets/" + bobPet + "/follow")
                        .param("petId", String.valueOf(alicePet))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
        mockMvc.perform(delete("/api/pets/" + bobPet + "/follow")
                        .param("petId", String.valueOf(alicePet))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10003));
    }

    // 缺必填 @RequestParam / 畸形 JSON 统一映射为 400 + 10004（不再裸 400 / 50000）
    @Test
    void missingParamAndMalformedJsonReturnStableBadRequest() throws Exception {
        Long bobPet = createPet(bobToken, "小咪", false);

        mockMvc.perform(delete("/api/pets/" + bobPet + "/follow")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10004));

        mockMvc.perform(post("/api/pets/" + bobPet + "/follow")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10004));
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
        return JsonPath.<Number>read(result.getResponse().getContentAsString(StandardCharsets.UTF_8),
                "$.data.id").longValue();
    }

    private List<String> notificationTypes(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.<List<String>>read(body, "$.data[*].type");
    }

    private Long readId(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.<Number>read(body, "$.data.id").longValue();
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
