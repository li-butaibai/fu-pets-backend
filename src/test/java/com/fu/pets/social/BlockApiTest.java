package com.fu.pets.social;

import com.fu.pets.social.identity.application.port.in.TokenService;
import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.application.moderation.port.in.BlockGuard;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end coverage for the two-level block endpoints and the {@link BlockGuard} port via
 * MockMvc + H2 test profile: a blocker blocks a pet (pet-level) or an account (account-level, which
 * cascades to every pet it owns), revokes it, and the guard port answers {@code isBlocked} /
 * {@code requireNotBlocked} (40001) accordingly.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BlockApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BlockGuard blockGuard;

    private static final long ALICE_ID = 2002L;
    private static final long BOB_ID = 2003L;

    private String aliceToken;
    private String bobToken;

    @BeforeEach
    void setUp() {
        cleanup();
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status) "
                + "VALUES (?, 'blocker', 'x', 'Alice', 'ENABLED')", ALICE_ID);
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status) "
                + "VALUES (?, 'blocked-owner', 'x', 'Bob', 'ENABLED')", BOB_ID);
        aliceToken = tokenService.issueAccessToken(ALICE_ID, "blocker");
        bobToken = tokenService.issueAccessToken(BOB_ID, "blocked-owner");
    }

    @AfterEach
    void cleanup() {
        jdbcTemplate.update("DELETE FROM block WHERE blocker_id IN (?, ?) "
                + "OR target_account_id IN (?, ?)", ALICE_ID, BOB_ID, ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM pet WHERE owner_id IN (?, ?)", ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM refresh_token WHERE user_id IN (?, ?)", ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM user_role WHERE user_id IN (?, ?)", ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM user_account WHERE id IN (?, ?)", ALICE_ID, BOB_ID);
    }

    // T5 / AC1
    @Test
    void petLevelBlockTakesEffectImmediately() throws Exception {
        Long petId = createPet(bobToken);

        MvcResult result = mockMvc.perform(post("/api/blocks")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(petBlock(petId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.level").value("PET"))
                .andExpect(jsonPath("$.data.targetPetId").value(petId))
                .andReturn();

        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(JsonPath.<Number>read(body, "$.data.id").longValue()).isPositive();

        assertThat(blockGuard.isBlocked(ALICE_ID, petId)).isTrue();
    }

    // T6 / AC2
    @Test
    void accountLevelBlockCascadesToEveryPetOfTheAccount() throws Exception {
        Long firstPet = createPet(bobToken);
        Long secondPet = createPet(bobToken);

        mockMvc.perform(post("/api/blocks")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(accountBlock(BOB_ID))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.level").value("ACCOUNT"))
                .andExpect(jsonPath("$.data.targetAccountId").value(BOB_ID));

        assertThat(blockGuard.isBlocked(ALICE_ID, firstPet)).isTrue();
        assertThat(blockGuard.isBlocked(ALICE_ID, secondPet)).isTrue();
    }

    // T7 / AC3
    @Test
    void revokeClearsTheBlock() throws Exception {
        Long petId = createPet(bobToken);
        Long blockId = createBlock(aliceToken, petBlock(petId));

        mockMvc.perform(delete("/api/blocks/" + blockId)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        assertThat(blockGuard.isBlocked(ALICE_ID, petId)).isFalse();
        assertThat(catchThrowableOfType(
                () -> blockGuard.requireNotBlocked(ALICE_ID, petId), SocialException.class)).isNull();
    }

    // T8 / AC4
    @Test
    void blockedPartyInteractionIsRejectedWith40001() throws Exception {
        Long petId = createPet(bobToken);
        createBlock(aliceToken, petBlock(petId));

        SocialException ex = catchThrowableOfType(
                () -> blockGuard.requireNotBlocked(ALICE_ID, petId), SocialException.class);
        assertThat(ex).isNotNull();
        assertThat(ex.errorCode()).isEqualTo(SocialErrorCode.BLOCKED_INTERACTION);
    }

    // T9 — conflict and non-existent targets
    @Test
    void duplicateOrMissingTargetReturns60002() throws Exception {
        Long petId = createPet(bobToken);
        createBlock(aliceToken, petBlock(petId));

        mockMvc.perform(post("/api/blocks")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(petBlock(petId))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(60002));

        mockMvc.perform(post("/api/blocks")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(petBlock(999999L))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(60002));

        mockMvc.perform(post("/api/blocks")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(accountBlock(999998L))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(60002));
    }

    // T10 — parameter errors
    @Test
    void invalidLevelOrMissingTargetReturns10004() throws Exception {
        mockMvc.perform(post("/api/blocks")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("level", "BIRD", "targetPetId", 1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10004));

        mockMvc.perform(post("/api/blocks")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("level", "PET"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10004));

        mockMvc.perform(post("/api/blocks")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("level", "ACCOUNT"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10004));
    }

    // T11 — revoke guards
    @Test
    void revokeGuardsNotFoundAndOwnership() throws Exception {
        Long petId = createPet(bobToken);
        Long blockId = createBlock(aliceToken, petBlock(petId));

        mockMvc.perform(delete("/api/blocks/999999")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10003));

        mockMvc.perform(delete("/api/blocks/" + blockId)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(10002));
    }

    private Map<String, Object> petBlock(Long petId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("level", "PET");
        body.put("targetPetId", petId);
        return body;
    }

    private Map<String, Object> accountBlock(Long accountId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("level", "ACCOUNT");
        body.put("targetAccountId", accountId);
        return body;
    }

    private Long createBlock(String token, Map<String, Object> body) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/blocks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        String response = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.<Number>read(response, "$.data.id").longValue();
    }

    private Long createPet(String token) throws Exception {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("species", "DOG");
        fields.put("nickname", "旺财");
        fields.put("avatarUrl", "/uploads/202612/a.png");
        MvcResult result = mockMvc.perform(post("/api/pets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(fields)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.<Number>read(body, "$.data.id").longValue();
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
